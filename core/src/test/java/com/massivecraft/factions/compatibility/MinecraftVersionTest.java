package com.massivecraft.factions.compatibility;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftVersionTest {

    @Test
    void parsesBukkitAndServerVersionStrings() {
        assertEquals(new MinecraftVersion(1, 8, 8), MinecraftVersion.parse("1.8.8-R0.1-SNAPSHOT"));
        assertEquals(new MinecraftVersion(1, 21, 4), MinecraftVersion.parse("git-Paper (MC: 1.21.4)"));
        assertNull(MinecraftVersion.parse("unknown"));
    }

    @Test
    void comparesVersionComponentsNumerically() {
        MinecraftVersion version = new MinecraftVersion(1, 20, 5);

        assertTrue(version.isAtLeast(1, 20, 5));
        assertTrue(version.isAtLeast(1, 19, 4));
        assertTrue(version.isBefore(1, 21, 0));
        assertFalse(version.isBefore(1, 20, 5));
    }
}
