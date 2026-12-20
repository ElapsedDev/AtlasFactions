package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.config.adapter.PhaseAdapter;
import com.massivecraft.factions.structure.FactionPhase;
import lombok.Getter;

import java.util.Collections;
import java.util.List;
import java.util.SortedMap;

@Getter
public final class RaidSettings {

    @ConfigValue(value = "raidtimer-settings.enabled", file = "menus.yml")
    private boolean enabled = true;

    @ConfigValue(value = "raidtimer-settings.raid-cooldown", file = "menus.yml")
    private long cooldown = 300_000L;

    @ConfigValue(
            value = "raidtimer-settings.raid-timer-end",
            file = "menus.yml",
            writeDefault = false
    )
    private List<String> endMessages = Collections.emptyList();

    @ConfigValue(
            value = "raidtimer-settings.raid-timer-initiate",
            file = "menus.yml",
            writeDefault = false
    )
    private List<String> initiateMessages = Collections.emptyList();

    @ConfigValue(
            value = "raidtimer-settings.raid-info",
            file = "menus.yml",
            writeDefault = false
    )
    private List<String> infoMessages = Collections.emptyList();

    @ConfigValue(
            value = "raidtimer-settings.phases",
            file = "menus.yml",
            adapter = PhaseAdapter.class,
            writeDefault = false
    )
    private SortedMap<Integer, FactionPhase> phases = Collections.emptySortedMap();

    public int getDefaultPhase() {
        // Existing raids still need their duration while starts and renewals are disabled.
        return phases.isEmpty() ? 0 : phases.lastKey();
    }
}
