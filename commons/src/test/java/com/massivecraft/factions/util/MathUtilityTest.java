package com.massivecraft.factions.util;

import com.massivecraft.factions.menu.MenuPage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MathUtilityTest {

    @Test
    void formatsPositiveAndNegativeValuesWithSuffixes() {
        assertEquals("999", MathUtility.format(999));
        assertEquals("1k", MathUtility.format(1_000));
        assertEquals("1.5k", MathUtility.format(1_500));
        assertEquals("-2M", MathUtility.format(-2_000_000));
    }

    @Test
    void calculatesBoundedPageRanges() {
        MenuPage firstPage = MathUtility.getPageNumber(95, 0, 10);
        MenuPage lastPage = MathUtility.getPageNumber(95, 20, 10);

        assertEquals(0, firstPage.getStart());
        assertEquals(10, firstPage.getEnd());
        assertEquals(90, lastPage.getStart());
        assertEquals(95, lastPage.getEnd());
    }

    @Test
    void producesRandomNumbersInsideInclusiveBounds() {
        for (int attempt = 0; attempt < 1_000; attempt++) {
            int value = MathUtility.randomInteger(-5, 5);
            assertTrue(value >= -5 && value <= 5);
        }

        assertEquals(7, MathUtility.randomInteger(7, 7));
    }
}
