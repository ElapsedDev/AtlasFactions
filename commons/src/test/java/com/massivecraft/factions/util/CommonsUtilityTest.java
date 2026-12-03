package com.massivecraft.factions.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommonsUtilityTest {

    @Test
    void convertsPositiveNumbersToRomanNumerals() {
        assertEquals("IV", RomanNumber.toRoman(4));
        assertEquals("MCMXCIV", RomanNumber.toRoman(1_994));
    }

    @Test
    void boldTextWidensLettersButKeepsSpacesTheSameWidth() {
        DefaultFontInfo letter = DefaultFontInfo.getDefaultFontInfo('A');
        DefaultFontInfo space = DefaultFontInfo.getDefaultFontInfo(' ');

        assertEquals(DefaultFontInfo.A, letter);
        assertEquals(letter.getLength() + 1, letter.getBoldLength());
        assertEquals(space.getLength(), space.getBoldLength());
    }
}
