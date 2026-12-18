package com.massivecraft.factions.concurrent;

import com.massivecraft.factions.spi.AsyncExecutor;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ManagedExecutors implements AsyncExecutor.Provider, AutoCloseable {

    private static final long SHUTDOWN_TIMEOUT_SECONDS = 5L;

    private final Logger logger;
    private final Map<AsyncExecutor.Lane, ThreadPoolExecutor> executors;
    private final AtomicBoolean accepting;
    private final ScheduledThreadPoolExecutor deadlines;

    public ManagedExecutors(Logger logger) {
        this(
                logger,
                Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors())),
                2,
                1,
                2,
                512,
                2048,
                256,
                256
        );
    }

    ManagedExecutors(Logger logger, int workerThreads, int packetThreads, int storageThreads,
                     int ioThreads, int workerQueueSize, int packetQueueSize,
                     int storageQueueSize, int ioQueueSize) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.executors = new EnumMap<>(AsyncExecutor.Lane.class);
        this.accepting = new AtomicBoolean(true);
        // A blocked I/O lane must not prevent its own timeouts from running.
        deadlines = new ScheduledThreadPoolExecutor(1, new NamedThreadFactory("atlas-deadline", logger));
        deadlines.setRemoveOnCancelPolicy(true);

        executors.put(
                AsyncExecutor.Lane.WORKER,
                createExecutor("atlas-worker", workerThreads, workerQueueSize)
        );
        executors.put(
                AsyncExecutor.Lane.PACKET,
                createExecutor("atlas-packet", packetThreads, packetQueueSize)
        );
        executors.put(
                AsyncExecutor.Lane.STORAGE,
                createExecutor("atlas-storage", storageThreads, storageQueueSize)
        );
        executors.put(
                AsyncExecutor.Lane.IO,
                createExecutor("atlas-io", ioThreads, ioQueueSize)
        );
    }

    @Override
    public <T> CompletableFuture<T> supply(String name, AsyncExecutor.Lane lane, Supplier<T> task) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(lane, "lane");
        Objects.requireNonNull(task, "task");

        CompletableFuture<T> result = new CompletableFuture<>();

        if (!accepting.get()) {
            result.completeExceptionally(new RejectedExecutionException(
                    "AtlasFactions is no longer accepting asynchronous work: " + name
            ));
            return result;
        }

        try {
            executors.get(lane).execute(new ManagedTask<>(name, task, result));
        } catch (RejectedExecutionException exception) {
            result.completeExceptionally(exception);
            logger.log(Level.WARNING, "Asynchronous task was rejected: " + name, exception);
        }

        return result;
    }

    public ScheduledFuture<?> scheduleTimeout(Runnable action, int delayMillis) {
        return deadlines.schedule(action, delayMillis, TimeUnit.MILLISECONDS);
    }

    public boolean isAccepting() {
        return accepting.get();
    }

    public int getPendingTaskCount(AsyncExecutor.Lane lane) {
        return executors.get(lane).getQueue().size();
    }

    @Override
    public void close() {
        accepting.set(false);
        deadlines.shutdown();

        for (ThreadPoolExecutor executor : executors.values()) {
            executor.shutdown();
        }

        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(SHUTDOWN_TIMEOUT_SECONDS);

        for (ThreadPoolExecutor executor : executors.values()) {
            long remaining = deadline - System.nanoTime();

            if (remaining <= 0L || !awaitTermination(executor, remaining)) {
                List<Runnable> abandonedTasks = executor.shutdownNow();

                for (Runnable abandonedTask : abandonedTasks) {
                    if (abandonedTask instanceof ManagedTask<?>) {
                        ((ManagedTask<?>) abandonedTask).cancelForShutdown();
                    }
                }

                logger.log(
                        Level.WARNING,
                        "Forced asynchronous executor shutdown with {0} queued task(s) abandoned.",
                        abandonedTasks.size()
                );
            }
        }
    }

    private ThreadPoolExecutor createExecutor(String name, int threads, int queueSize) {
        if (threads < 1) throw new IllegalArgumentException("threads must be at least 1");
        if (queueSize < 1) throw new IllegalArgumentException("queueSize must be at least 1");

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                threads,
                threads,
                30L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queueSize),
                new NamedThreadFactory(name, logger),
                new ThreadPoolExecutor.AbortPolicy()
        );

        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    private boolean awaitTermination(ThreadPoolExecutor executor, long timeoutNanos) {
        try {
            return executor.awaitTermination(timeoutNanos, TimeUnit.NANOSECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static final class NamedThreadFactory implements ThreadFactory {

        private final String name;
        private final Logger logger;
        private final AtomicInteger counter;

        private NamedThreadFactory(String name, Logger logger) {
            this.name = name;
            this.logger = logger;
            this.counter = new AtomicInteger();
        }

        @Override
        public Thread newThread(Runnable task) {
            Thread thread = new Thread(task, name + "-" + counter.incrementAndGet());
            thread.setDaemon(true);
            thread.setUncaughtExceptionHandler((failedThread, failure) -> logger.log(
                    Level.SEVERE,
                    "Uncaught failure on " + failedThread.getName(),
                    failure
            ));
            return thread;
        }
    }

    private final class ManagedTask<T> implements Runnable {

        private final String name;
        private final Supplier<T> task;
        private final CompletableFuture<T> result;

        private ManagedTask(String name, Supplier<T> task, CompletableFuture<T> result) {
            this.name = name;
            this.task = task;
            this.result = result;
        }

        @Override
        public void run() {
            if (result.isCancelled()) return;

            try {
                result.complete(task.get());
            } catch (Throwable failure) {
                result.completeExceptionally(failure);
                logger.log(Level.SEVERE, "Asynchronous task failed: " + name, failure);
            }
        }

        private void cancelForShutdown() {
            result.completeExceptionally(new CancellationException(
                    "Asynchronous task was cancelled during shutdown: " + name
            ));
        }
    }
}
