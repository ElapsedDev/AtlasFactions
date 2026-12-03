package com.massivecraft.factions.databases;

import com.massivecraft.factions.spi.TaskScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CacheStateTest {

    @BeforeEach
    void setUp() {
        Cache.shutdown();
        Cache.initialize();
    }

    @AfterEach
    void tearDown() {
        Cache.shutdown();
    }

    @Test
    void stuckStateOwnsAndCancelsItsTask() {
        UUID playerId = UUID.randomUUID();
        TestTaskHandle task = new TestTaskHandle();
        long expiration = System.currentTimeMillis() + 30_000L;

        Cache.getInstance().trackFactionStuck(playerId, task, expiration);

        assertTrue(Cache.getInstance().hasFactionStuck(playerId));
        assertEquals(expiration, Cache.getInstance().getFactionStuckExpiration(playerId));

        assertTrue(Cache.getInstance().clearFactionStuck(playerId));
        assertTrue(task.cancelled);
        assertFalse(Cache.getInstance().hasFactionStuck(playerId));
    }

    private static final class TestTaskHandle implements TaskScheduler.TaskHandle {

        private boolean cancelled;

        @Override
        public String getName() {
            return "stuck-test";
        }

        @Override
        public int getTaskId() {
            return 1;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }

        @Override
        public void cancel() {
            cancelled = true;
        }
    }
}
