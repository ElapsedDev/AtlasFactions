package com.massivecraft.factions.integration.worldguard.v6;

import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.sk89q.worldedit.BlockVector;
import com.sk89q.worldguard.protection.regions.GlobalProtectedRegion;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldGuard6RegionProviderTest {

    @Test
    void acceptsOnlyEnabledWorldGuardSix() {
        WorldGuard6RegionProvider provider = new WorldGuard6RegionProvider();

        assertTrue(provider.supports(new IntegrationEnvironment("WorldGuard", "6.2.2", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("WorldGuard", "6.2.2", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("WorldGuard", "7.0.4", true)));
    }

    @Test
    void chunkProbeIgnoresGlobalRegionAndFindsPhysicalOverlap() {
        ProtectedRegion global = new GlobalProtectedRegion("__global__");
        ProtectedRegion overlapping = new ProtectedCuboidRegion(
                "spawn",
                new BlockVector(2, 0, 2),
                new BlockVector(8, 100, 8)
        );
        ProtectedRegion distant = new ProtectedCuboidRegion(
                "distant",
                new BlockVector(32, 0, 32),
                new BlockVector(40, 100, 40)
        );

        assertFalse(WorldGuard6RegionIntegration.intersectsChunk(Collections.singletonList(global), 0, 0, 256));
        assertTrue(WorldGuard6RegionIntegration.intersectsChunk(Arrays.asList(global, overlapping), 0, 0, 256));
        assertFalse(WorldGuard6RegionIntegration.intersectsChunk(Arrays.asList(global, distant), 0, 0, 256));
    }
}
