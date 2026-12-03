package com.massivecraft.factions.concurrent;

import com.massivecraft.factions.spi.AsyncExecutor;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManagedExecutorsTest {

    @Test
    void runsWorkOnNamedLaneThread() {
        ManagedExecutors executors = createExecutors();

        try {
            String threadName = executors.supply(
                    "packet-test",
                    AsyncExecutor.Lane.PACKET,
                    () -> Thread.currentThread().getName()
            ).join();

            assertTrue(threadName.startsWith("atlas-packet-"));
        } finally {
            executors.close();
        }
    }

    @Test
    void taskFailureCompletesFutureExceptionally() {
        ManagedExecutors executors = createExecutors();

        try {
            assertThrows(CompletionException.class, () -> executors.supply(
                    "failure-test",
                    AsyncExecutor.Lane.WORKER,
                    () -> {
                        throw new IllegalStateException("synthetic failure");
                    }
            ).join());
        } finally {
            executors.close();
        }
    }

    @Test
    void boundedQueueRejectsExcessWorkAndCloseRejectsNewWork() throws Exception {
        ManagedExecutors executors = new ManagedExecutors(
                Logger.getAnonymousLogger(),
                1,
                1,
                1,
                1,
                1,
                1,
                1,
                1
        );
        CountDownLatch running = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        executors.supply("running", AsyncExecutor.Lane.WORKER, () -> {
            running.countDown();
            await(release);
            return null;
        });

        assertTrue(running.await(2, TimeUnit.SECONDS));
        executors.supply("queued", AsyncExecutor.Lane.WORKER, () -> null);

        assertTrue(executors.supply(
                "rejected",
                AsyncExecutor.Lane.WORKER,
                () -> null
        ).isCompletedExceptionally());

        release.countDown();
        executors.close();

        assertFalse(executors.isAccepting());
        assertTrue(executors.supply(
                "after-close",
                AsyncExecutor.Lane.WORKER,
                () -> null
        ).isCompletedExceptionally());
        assertEquals(0, executors.getPendingTaskCount(AsyncExecutor.Lane.WORKER));
    }

    @Test
    void cancelledQueuedWorkDoesNotRunLater() throws Exception {
        ManagedExecutors executors = createExecutors();
        CountDownLatch running = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean queuedRan = new AtomicBoolean();

        CompletableFuture<Void> active = executors.supply(
                "active",
                AsyncExecutor.Lane.WORKER,
                () -> {
                    running.countDown();
                    await(release);
                    return null;
                }
        );

        assertTrue(running.await(2L, TimeUnit.SECONDS));

        CompletableFuture<Void> queued = executors.supply(
                "cancelled",
                AsyncExecutor.Lane.WORKER,
                () -> {
                    queuedRan.set(true);
                    return null;
                }
        );

        assertTrue(queued.cancel(false));
        release.countDown();
        active.join();
        executors.close();

        assertFalse(queuedRan.get());
    }

    private ManagedExecutors createExecutors() {
        return new ManagedExecutors(Logger.getAnonymousLogger(), 1, 1, 1, 1, 8, 8, 8, 8);
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
