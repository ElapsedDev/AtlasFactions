package com.massivecraft.factions.util;

import com.massivecraft.factions.menu.MenuPage;

import java.awt.*;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

public class MathUtility {

    private static final NavigableMap<Long, String> suffixes = new TreeMap<>();

    static {
        suffixes.put(1_000L, "k");
        suffixes.put(1_000_000L, "M");
        suffixes.put(1_000_000_000L, "G");
        suffixes.put(1_000_000_000_000L, "T");
        suffixes.put(1_000_000_000_000_000L, "P");
        suffixes.put(1_000_000_000_000_000_000L, "E");
    }

    public static String format(long value) {
        //Long.MIN_VALUE == -Long.MIN_VALUE so we need an adjustment here
        if (value == Long.MIN_VALUE) return format(Long.MIN_VALUE + 1);
        if (value < 0) return "-" + format(-value);
        if (value < 1000) return Long.toString(value); //deal with easy case

        Map.Entry<Long, String> e = suffixes.floorEntry(value);
        Long divideBy = e.getKey();
        String suffix = e.getValue();

        long truncated = value / (divideBy / 10); //the number part of the output times 10
        boolean hasDecimal = truncated < 100 && (truncated / 10d) != (truncated / 10);
        return hasDecimal ? (truncated / 10d) + suffix : (truncated / 10) + suffix;
    }

    public static boolean isBetween(Integer input, Integer min, Integer max){
        return input >= min && input <= max;
    }

    public static int convertToPositive(int input){
        return Math.abs(input);
    }

    public static String getCorrectPronumeral(String text, int input) {
        return text + (input == 1 ? "" : "s");
    }

    public static boolean getRandPercent(final int percent) {
        return ThreadLocalRandom.current().nextInt(100) <= percent;
    }

    public static boolean getRandPercent(final double percent) {
        return ThreadLocalRandom.current().nextDouble(100) <= percent;
    }

    public static int randomInteger(int min, int max){
        int realMin = Math.min(min, max);
        int realMax = Math.max(min, max);
        int exclusiveSize = realMax-realMin;
        return ThreadLocalRandom.current().nextInt(exclusiveSize + 1) + realMin;
    }

    public static double randomDouble(double min, double max){
        double realMin = Math.min(min, max);
        double realMax = Math.max(min, max);
        double exclusiveSize = realMax-realMin;

        return ThreadLocalRandom.current().nextDouble() * exclusiveSize + realMin;
    }

    public static Color getColor(int percent) {
        float f = percent;
        float f1 = 100;
        float f2 = Math.max(0.0F, Math.min(f, f1) / f1);
        int color = Color.HSBtoRGB(f2 / 3.0F, 1.0F, 1.0F) | 0xFF000000;
        return new Color(color);
    }

    public static MenuPage getPageNumber(int size, int page, int entries) {

        int pageHeight = entries;
        int pagenumber = page;
        int pagecount = (size / pageHeight) + 1;

        if (pagenumber > pagecount) pagenumber = pagecount;
        if (pagenumber < 1) pagenumber = 1;

        int start = (pagenumber - 1) * pageHeight;
        int end = start + pageHeight;
        if (end > size) end = size;


        return new MenuPage(start, end);
    }

}
