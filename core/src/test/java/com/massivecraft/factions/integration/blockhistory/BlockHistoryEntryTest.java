package com.massivecraft.factions.integration.blockhistory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockHistoryEntryTest {

    @Test
    void normalizesUnsafeValues() {
        BlockHistoryEntry entry = new BlockHistoryEntry(-1L, null, null, null);

        assertEquals(0L, entry.getTime());
        assertEquals("", entry.getAction());
        assertEquals("", entry.getPlayer());
        assertEquals("", entry.getBlockType());
    }
}
