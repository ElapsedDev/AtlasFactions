package com.massivecraft.factions.tasks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PositionCheckUpdateTest {

    @Test
    void factionChangesUseIdValues() {
        assertFalse(PositionCheckUpdate.hasChangedFaction(new String("17"), new String("17")));
        assertTrue(PositionCheckUpdate.hasChangedFaction("17", "18"));
        assertTrue(PositionCheckUpdate.hasChangedFaction(null, "18"));
        assertFalse(PositionCheckUpdate.hasChangedFaction(null, null));
    }
}
