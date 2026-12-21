package com.massivecraft.factions.modules.progression;

import java.util.Locale;

public enum ProgressSource {
    WALL_CHECKS, BUFFER_CHECKS, MISSIONS, MISSION_COMPLETIONS, SPAWNERS, RAID_HITS, FISH, ENEMY_KILLS, TASKS;

    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static ProgressSource parse(String key) {
        return valueOf(key.replace('-', '_').toUpperCase(Locale.ROOT));
    }
}
