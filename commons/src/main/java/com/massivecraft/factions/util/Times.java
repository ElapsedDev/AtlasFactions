package com.massivecraft.factions.util;

import java.util.concurrent.TimeUnit;

public enum Times {

    TWELVE_AM(12, "am", 0),
    ONE_AM(1, "am", 1),
    TWO_AM(2, "am", 2),
    THREE_AM(3, "am", 3),
    FOUR_AM(4, "am", 4),
    FIVE_AM(5, "am", 5),
    SIX_AM(6, "am", 6),
    SEVEN_AM(7, "am", 7),
    EIGHT_AM(8, "am", 8),
    NINE_AM(9, "am", 9),
    TEN_AM(10, "am", 10),
    ELEVEN_AM(11, "am", 11),
    TWELVE_PM(12, "pm", 12),
    ONE_PM(1, "pm", 13),
    TWO_PM(2, "pm", 14),
    THREE_PM(3, "pm", 15),
    FOUR_PM(4, "pm", 16),
    FIVE_PM(5, "pm", 17),
    SIX_PM(6, "pm", 18),
    SEVEN_PM(7, "pm", 19),
    EIGHT_PM(8, "pm", 20),
    NINE_PM(9, "pm", 21),
    TEN_PM(10, "pm", 22),
    ELEVEN_PM(11, "pm", 23);

    private int hour12, hour24;
    private String meridiem;

    Times(int hour12, String meridiem, int hour24) {
        this.hour12 = hour12;
        this.meridiem = meridiem;
        this.hour24 = hour24;
    }

    public static Times addHours(int start, int duration) {

        int result = (start + duration) % 24;
        if (result < 0) result += 24;

        return fromMilitaryHour(result);
    }

    public static Times fromMilitaryHour(int time) {

        for (Times times : Times.values()) {
            if (times.getHour24() == time) return times;
        }

        return null;
    }

    public static String getDurationBreakdown(long millis) {
        if (millis < 0) return "0";

        long days = TimeUnit.MILLISECONDS.toDays(millis);
        millis -= TimeUnit.DAYS.toMillis(days);
        long hours = TimeUnit.MILLISECONDS.toHours(millis);
        millis -= TimeUnit.HOURS.toMillis(hours);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(millis);
        millis -= TimeUnit.MINUTES.toMillis(minutes);
        long seconds = TimeUnit.MILLISECONDS.toSeconds(millis);

        StringBuilder sb = new StringBuilder(64);

        if (days != 0) {
            sb.append(days);
            sb.append(" D ");
        }

        if (hours != 0) {
            sb.append(hours);
            sb.append(" Hr ");
        }

        if (minutes != 0) {
            sb.append(minutes);
            sb.append(" Min ");
        }

        sb.append(seconds);
        sb.append(" Sec");

        return sb.toString();
    }

    public int getHour12() {
        return hour12;
    }

    public int getHour24() {
        return hour24;
    }

    public void setHour12(int hour12) {
        this.hour12 = hour12;
    }

    public void setHour24(int hour24) {
        this.hour24 = hour24;
    }

    public String getMeridiem() {
        return meridiem;
    }

    public void setMeridiem(String meridiem) {
        this.meridiem = meridiem;
    }
}
