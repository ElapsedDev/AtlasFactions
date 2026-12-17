package com.massivecraft.factions.modules.activity;

import java.util.Locale;

public enum ActivityMetric {
    PLAYTIME, KILLS, DEATHS,
    MONEY_IN, MONEY_OUT, TNT_IN, TNT_OUT, EXP_IN, EXP_OUT, SPAWNERS, MISSIONS, RAID_HITS;

    private final String key = name().toLowerCase(Locale.ROOT).replace('_', '-');

    public boolean isContribution() {
        return this != PLAYTIME && this != KILLS && this != DEATHS;
    }

    public String key() {
        return key;
    }
}
