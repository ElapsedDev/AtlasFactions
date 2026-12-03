package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.FLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapClaimBoundsTest {

    @Test
    void comparesAbsoluteChunkCoordinatesToThePlayersMap() {
        FLocation center = new FLocation("world", -120, 300);
        assertTrue(CmdClaimAt.withinMap(center, -144, 292, 49, 17, false));
        assertTrue(CmdClaimAt.withinMap(center, -96, 308, 49, 17, false));
        assertFalse(CmdClaimAt.withinMap(center, -145, 300, 49, 17, false));
        assertFalse(CmdClaimAt.withinMap(center, -95, 300, 49, 17, false));
        assertFalse(CmdClaimAt.withinMap(center, -120, 291, 49, 17, false));
        assertFalse(CmdClaimAt.withinMap(center, -120, 308, 49, 17, true));
        assertFalse(CmdClaimAt.withinMap(center, Integer.MIN_VALUE, 300, 49, 17, false));
    }
}
