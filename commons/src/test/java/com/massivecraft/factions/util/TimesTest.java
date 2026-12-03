package com.massivecraft.factions.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimesTest {

    @Test
    void wrapsMilitaryHoursInBothDirections() {
        assertEquals(Times.ONE_AM, Times.addHours(23, 2));
        assertEquals(Times.ELEVEN_PM, Times.addHours(1, -2));
        assertEquals(Times.TWELVE_PM, Times.fromMilitaryHour(12));
    }

    @Test
    void formatsDurationBreakdown() {
        long duration = 86_400_000L + 7_200_000L + 180_000L + 4_000L;

        assertEquals("1 D 2 Hr 3 Min 4 Sec", Times.getDurationBreakdown(duration));
        assertEquals("0", Times.getDurationBreakdown(-1));
    }
}
