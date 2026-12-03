package com.massivecraft.factions.spi;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AsyncExecutorTest {

    @AfterEach
    void resetProvider() {
        AsyncExecutor.reset();
    }

    @Test
    void installedProviderReceivesNamedExecutionLane() {
        RecordingProvider provider = new RecordingProvider();
        AsyncExecutor.install(provider);

        String result = AsyncExecutor.supplyWorker("lookup", () -> "complete").join();

        assertEquals("complete", result);
        assertEquals("lookup", provider.name);
        assertEquals(AsyncExecutor.Lane.WORKER, provider.lane);
    }

    @Test
    void ioWorkUsesTheDedicatedLane() {
        RecordingProvider provider = new RecordingProvider();
        AsyncExecutor.install(provider);

        String result = AsyncExecutor.supplyIo("remote-lookup", () -> "complete").join();

        assertEquals("complete", result);
        assertEquals("remote-lookup", provider.name);
        assertEquals(AsyncExecutor.Lane.IO, provider.lane);
    }

    @Test
    void executionFailsClearlyWithoutAnActivePlatform() {
        assertThrows(
                IllegalStateException.class,
                () -> AsyncExecutor.runPacket("packet", () -> {})
        );
    }

    private static final class RecordingProvider implements AsyncExecutor.Provider {

        private String name;
        private AsyncExecutor.Lane lane;

        @Override
        public <T> CompletableFuture<T> supply(String name, AsyncExecutor.Lane lane,
                                                Supplier<T> task) {
            this.name = name;
            this.lane = lane;
            return CompletableFuture.completedFuture(task.get());
        }
    }
}
