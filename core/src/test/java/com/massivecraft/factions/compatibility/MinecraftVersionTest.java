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
    void parsesPaperCalendarVersionsWithoutConfusingBuildNumbersWithPatches() {
        MinecraftVersion version = new MinecraftVersion(26, 4, 1);
        assertEquals(version, MinecraftVersion.parse("26.4.1.build.74-alpha"));
        assertEquals(version, MinecraftVersion.parse("Paper 26.4.1-74-main@9f4248b"));
        assertEquals(new MinecraftVersion(26, 1, 0), MinecraftVersion.parse("26.1.build.42-beta"));
        assertTrue(version.isAtLeast(1, 21, 11));
        assertNull(MinecraftVersion.parse("2026.4.1"));
        assertNull(MinecraftVersion.parse("unrecognized 2.1.20"));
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
