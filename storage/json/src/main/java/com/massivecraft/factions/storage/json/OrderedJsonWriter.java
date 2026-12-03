package com.massivecraft.factions.storage.json;


import java.io.File;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Serializes JSON file writes and keeps only the newest queued revision for each file.
 */
public final class OrderedJsonWriter implements AutoCloseable {

    private static final int DEFAULT_MAX_PENDING_FILES = 128;
    private static final long DEFAULT_WAIT_TIMEOUT_MILLIS = 10_000L;
    private static final long DEFAULT_SHUTDOWN_TIMEOUT_MILLIS = 5_000L;

    private final Object monitor;
    private final Logger logger;
    private final int maxPendingFiles;
    private final long waitTimeoutMillis;
    private final long shutdownTimeoutMillis;
    private final Map<String, PendingWrite> pendingWrites;
    private final Thread worker;

    private boolean accepting;
    private boolean closing;
    private boolean writing;
    private long nextRevision;

    public OrderedJsonWriter(Logger logger) {
        this(
                logger,
                DEFAULT_MAX_PENDING_FILES,
                DEFAULT_WAIT_TIMEOUT_MILLIS,
                DEFAULT_SHUTDOWN_TIMEOUT_MILLIS
        );
    }

    OrderedJsonWriter(Logger logger, int maxPendingFiles, long waitTimeoutMillis,
                      long shutdownTimeoutMillis) {
        if (maxPendingFiles < 1) {
            throw new IllegalArgumentException("maxPendingFiles must be at least 1");
        }

        if (waitTimeoutMillis < 1L) {
            throw new IllegalArgumentException("waitTimeoutMillis must be at least 1");
        }

        if (shutdownTimeoutMillis < 1L) {
            throw new IllegalArgumentException("shutdownTimeoutMillis must be at least 1");
        }

        this.monitor = new Object();
        this.logger = Objects.requireNonNull(logger, "logger");
        this.maxPendingFiles = maxPendingFiles;
        this.waitTimeoutMillis = waitTimeoutMillis;
        this.shutdownTimeoutMillis = shutdownTimeoutMillis;
        this.pendingWrites = new LinkedHashMap<>();
        this.accepting = true;

        this.worker = new Thread(this::runWriter, "atlas-json-writer");
        this.worker.setDaemon(true);
        this.worker.setUncaughtExceptionHandler((thread, failure) -> logger.log(
                Level.SEVERE,
                "Uncaught failure on " + thread.getName(),
                failure
        ));
        this.worker.start();
    }

    public CompletableFuture<WriteResult> submit(String fileKey, Runnable writeAction) {
        String normalizedKey = requireKey(fileKey);
        Objects.requireNonNull(writeAction, "writeAction");

        PendingWrite pending;

        synchronized (monitor) {
            if (!accepting) {
                throw new RejectedExecutionException("The JSON writer is no longer accepting writes");
            }

            if (!pendingWrites.containsKey(normalizedKey)
                    && pendingWrites.size() >= maxPendingFiles) {
                throw new RejectedExecutionException(
                        "The JSON writer queue is full with " + maxPendingFiles + " pending files"
                );
            }

            pending = new PendingWrite(normalizedKey, ++nextRevision, writeAction);
            PendingWrite replaced = pendingWrites.put(normalizedKey, pending);

            if (replaced != null) {
                pending.completion.whenComplete((result, failure) -> {
                    if (failure != null) {
                        replaced.completion.completeExceptionally(failure);
                        return;
                    }

                    replaced.completion.complete(new WriteResult(
                            replaced.fileKey,
                            replaced.revision,
                            WriteStatus.COALESCED
                    ));
                });
            }

            monitor.notifyAll();
        }

        return pending.completion;
    }

    public WriteResult write(String fileKey, Runnable writeAction, boolean waitForCompletion) {
        CompletableFuture<WriteResult> completion = submit(fileKey, writeAction);
        return waitForCompletion ? await(completion) : null;
    }

    public boolean isAccepting() {
        synchronized (monitor) {
            return accepting;
        }
    }

    public int getPendingWriteCount() {
        synchronized (monitor) {
            return pendingWrites.size() + (writing ? 1 : 0);
        }
    }

    @Override
    public void close() {
        synchronized (monitor) {
            if (!closing) {
                accepting = false;
                closing = true;
                monitor.notifyAll();
            }
        }

        try {
            worker.join(shutdownTimeoutMillis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            failPending(exception);
            throw new JsonStorageException("Interrupted while flushing queued JSON writes", exception);
        }

        if (!worker.isAlive()) return;

        TimeoutException timeout = new TimeoutException(
                "JSON writer did not flush within " + shutdownTimeoutMillis + "ms"
        );
        worker.interrupt();
        failPending(timeout);
        throw new JsonStorageException(timeout.getMessage(), timeout);
    }

    private void runWriter() {
        while (true) {
            PendingWrite pending;

            synchronized (monitor) {
                while (pendingWrites.isEmpty() && !closing) {
                    try {
                        monitor.wait();
                    } catch (InterruptedException exception) {
                        if (closing) return;
                        Thread.currentThread().interrupt();
                        failPending(exception);
                        return;
                    }
                }

                if (pendingWrites.isEmpty() && closing) return;

                Iterator<PendingWrite> iterator = pendingWrites.values().iterator();
                pending = iterator.next();
                iterator.remove();
                writing = true;
            }

            try {
                pending.writeAction.run();
                pending.completion.complete(new WriteResult(
                        pending.fileKey,
                        pending.revision,
                        WriteStatus.WRITTEN
                ));
            } catch (Throwable failure) {
                pending.completion.completeExceptionally(failure);
                logger.log(
                        Level.SEVERE,
                        "JSON write failed for " + new File(pending.fileKey).getName(),
                        failure
                );
            } finally {
                synchronized (monitor) {
                    writing = false;
                    monitor.notifyAll();
                }
            }
        }
    }

    private WriteResult await(CompletableFuture<WriteResult> completion) {
        try {
            return completion.get(waitTimeoutMillis, TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new JsonStorageException("Interrupted while waiting for a JSON write", exception);
        } catch (TimeoutException exception) {
            throw new JsonStorageException(
                    "Timed out after " + waitTimeoutMillis + "ms while waiting for a JSON write",
                    exception
            );
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();

            if (cause instanceof JsonStorageException) {
                throw (JsonStorageException) cause;
            }

            throw new JsonStorageException("Queued JSON write failed", cause);
        }
    }

    private void failPending(Throwable failure) {
        synchronized (monitor) {
            accepting = false;
            closing = true;

            for (PendingWrite pending : pendingWrites.values()) {
                pending.completion.completeExceptionally(failure);
            }

            pendingWrites.clear();
            monitor.notifyAll();
        }
    }

    private static String requireKey(String fileKey) {
        if (fileKey == null || fileKey.trim().isEmpty()) {
            throw new IllegalArgumentException("fileKey cannot be empty");
        }

        return fileKey;
    }

    public enum WriteStatus {
        WRITTEN,
        COALESCED
    }

    public static final class WriteResult {

        private final String fileKey;
        private final long revision;
        private final WriteStatus status;

        private WriteResult(String fileKey, long revision, WriteStatus status) {
            this.fileKey = fileKey;
            this.revision = revision;
            this.status = status;
        }

        public String getFileKey() {
            return fileKey;
        }

        public long getRevision() {
            return revision;
        }

        public WriteStatus getStatus() {
            return status;
        }
    }

    private static final class PendingWrite {

        private final String fileKey;
        private final long revision;
        private final Runnable writeAction;
        private final CompletableFuture<WriteResult> completion;

        private PendingWrite(String fileKey, long revision, Runnable writeAction) {
            this.fileKey = fileKey;
            this.revision = revision;
            this.writeAction = writeAction;
            this.completion = new CompletableFuture<>();
        }
    }
}
