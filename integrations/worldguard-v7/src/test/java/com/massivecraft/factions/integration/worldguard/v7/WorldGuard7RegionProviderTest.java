package com.massivecraft.factions.integration.worldguard.v7;

import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.protection.regions.GlobalProtectedRegion;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldGuard7RegionProviderTest {

    @Test
    void acceptsOnlyEnabledWorldGuardSeven() {
        WorldGuard7RegionProvider provider = new WorldGuard7RegionProvider();

        assertTrue(provider.supports(new IntegrationEnvironment("WorldGuard", "7.0.4", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("WorldGuard", "7.0.4", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("WorldGuard", "6.2.2", true)));
    }

    @Test
    void chunkProbeIgnoresGlobalRegionAndFindsNegativeHeightOverlap() {
        ProtectedRegion global = new GlobalProtectedRegion("__global__");
        ProtectedRegion overlapping = new ProtectedCuboidRegion(
                "deep-base",
                BlockVector3.at(2, -64, 2),
                BlockVector3.at(8, -1, 8)
        );
        ProtectedRegion distant = new ProtectedCuboidRegion(
                "distant",
                BlockVector3.at(32, -64, 32),
                BlockVector3.at(40, -1, 40)
        );

        assertFalse(WorldGuard7RegionIntegration.intersectsChunk(Collections.singletonList(global), 0, 0, 256));
        assertTrue(WorldGuard7RegionIntegration.intersectsChunk(Arrays.asList(global, overlapping), 0, 0, 256));
        assertFalse(WorldGuard7RegionIntegration.intersectsChunk(Arrays.asList(global, distant), 0, 0, 256));
    }
}
