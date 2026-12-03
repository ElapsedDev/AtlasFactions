package com.massivecraft.factions.integration.regions;

import com.massivecraft.factions.FLocation;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SafeRegionIntegrationTest {

    @Test
    void unavailableIntegrationCannotGrantBuildPriorityOrBlockUnconfiguredClaims() {
        RegionIntegration unavailable = new UnavailableRegionIntegration();

        assertTrue(unavailable.canCombatInRegion(null));
        assertFalse(unavailable.canBuildInRegion(null, null));
        assertFalse(unavailable.isRegionInChunk((FLocation) null));
        assertFalse(unavailable.isRegionInChunk((Location) null));
        assertFalse(unavailable.isRegionInChunk((Chunk) null));
    }

    @Test
    void preservesEstablishedRegionHookMethodDescriptors() throws NoSuchMethodException {
        assertSame(void.class, RegionHook.class.getDeclaredMethod("integrate").getReturnType());
        assertSame(
                RegionIntegration.class,
                RegionHook.class.getDeclaredMethod("getInstance").getReturnType()
        );
    }

    @Test
    void runtimeFailuresDenyProtectedDecisionsAndLogOncePerOperation() {
        AtomicInteger reports = new AtomicInteger();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                reports.incrementAndGet();
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });

        RegionIntegration safe = new SafeRegionIntegration(new FailingRegionIntegration(), logger);

        assertFalse(safe.canCombatInRegion(null));
        assertFalse(safe.canCombatInRegion(null));
        assertFalse(safe.canBuildInRegion(null, null));
        assertTrue(safe.isRegionInChunk((FLocation) null));
        assertTrue(safe.isRegionInChunk((Location) null));
        assertTrue(safe.isRegionInChunk((Chunk) null));
        assertEquals(5, reports.get());
    }

    private static final class FailingRegionIntegration implements RegionIntegration {

        @Override
        public String getId() {
            return "failing";
        }

        @Override
        public String getName() {
            return "Failing";
        }

        @Override
        public boolean canCombatInRegion(Player player) {
            throw new IllegalStateException("synthetic combat failure");
        }

        @Override
        public boolean canBuildInRegion(Player player, Location location) {
            throw new IllegalStateException("synthetic build failure");
        }

        @Override
        public boolean isRegionInChunk(FLocation location) {
            throw new IllegalStateException("synthetic faction location failure");
        }

        @Override
        public boolean isRegionInChunk(Location location) {
            throw new IllegalStateException("synthetic location failure");
        }

        @Override
        public boolean isRegionInChunk(Chunk chunk) {
            throw new IllegalStateException("synthetic chunk failure");
        }

        @Override
        public void close() {}
    }
}
