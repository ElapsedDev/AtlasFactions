package com.massivecraft.factions.storage.json;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderedJsonWriterTest {

    @Test
    void coalescesQueuedFileWritesWithoutLettingAnOlderWaitCompleteEarly() throws Exception {
        OrderedJsonWriter writer = writer();
        List<Integer> writes = Collections.synchronizedList(new ArrayList<Integer>());
        CountDownLatch active = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        CompletableFuture<OrderedJsonWriter.WriteResult> first = writer.submit("factions", () -> {
            active.countDown();
            await(release);
            writes.add(1);
        });

        assertTrue(active.await(1L, TimeUnit.SECONDS));

        CompletableFuture<OrderedJsonWriter.WriteResult> second = writer.submit(
                "factions",
                () -> writes.add(2)
        );
        CompletableFuture<OrderedJsonWriter.WriteResult> third = writer.submit(
                "factions",
                () -> writes.add(3)
        );

        assertFalse(second.isDone());
        release.countDown();

        assertEquals(OrderedJsonWriter.WriteStatus.WRITTEN, first.get().getStatus());
        assertEquals(OrderedJsonWriter.WriteStatus.COALESCED, second.get().getStatus());
        assertEquals(OrderedJsonWriter.WriteStatus.WRITTEN, third.get().getStatus());
        assertEquals(Arrays.asList(1, 3), writes);

        writer.close();
    }

    @Test
    void preservesSubmissionOrderAcrossDifferentFiles() throws Exception {
        OrderedJsonWriter writer = writer();
        List<String> writes = Collections.synchronizedList(new ArrayList<String>());

        CompletableFuture<OrderedJsonWriter.WriteResult> factions = writer.submit(
                "factions",
                () -> writes.add("factions")
        );
        CompletableFuture<OrderedJsonWriter.WriteResult> players = writer.submit(
                "players",
                () -> writes.add("players")
        );
        CompletableFuture<OrderedJsonWriter.WriteResult> board = writer.submit(
                "board",
                () -> writes.add("board")
        );

        CompletableFuture.allOf(factions, players, board).get(1L, TimeUnit.SECONDS);
        assertEquals(Arrays.asList("factions", "players", "board"), writes);

        writer.close();
    }

    @Test
    void closeFlushesAcceptedWritesAndRejectsNewOnes() {
        OrderedJsonWriter writer = writer();
        List<String> writes = Collections.synchronizedList(new ArrayList<String>());

        writer.submit("factions", () -> writes.add("saved"));
        writer.close();

        assertEquals(Collections.singletonList("saved"), writes);
        assertFalse(writer.isAccepting());
        assertEquals(0, writer.getPendingWriteCount());
        assertThrows(
                RejectedExecutionException.class,
                () -> writer.submit("players", () -> {
                })
        );
    }

    @Test
    void rejectsAnotherFileWhenTheBoundedQueueIsFull() throws Exception {
        OrderedJsonWriter writer = new OrderedJsonWriter(
                Logger.getAnonymousLogger(),
                1,
                1_000L,
                1_000L
        );
        CountDownLatch active = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        writer.submit("active", () -> {
            active.countDown();
            await(release);
        });
        assertTrue(active.await(1L, TimeUnit.SECONDS));

        writer.submit("queued", () -> {
        });
        assertThrows(
                RejectedExecutionException.class,
                () -> writer.submit("overflow", () -> {
                })
        );

        release.countDown();
        writer.close();
    }

    @Test
    void synchronousWriteSurfacesStorageFailure() {
        OrderedJsonWriter writer = writer();

        assertThrows(JsonStorageException.class, () -> writer.write("factions", () -> {
            throw new JsonStorageException("synthetic failure");
        }, true));

        writer.close();
    }

    private OrderedJsonWriter writer() {
        return new OrderedJsonWriter(Logger.getAnonymousLogger(), 8, 1_000L, 1_000L);
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(1L, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out waiting for test release");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
