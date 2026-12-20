package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.config.adapter.PhaseAdapter;
import com.massivecraft.factions.structure.FactionPhase;
import com.massivecraft.factions.structure.Role;
import lombok.Getter;

import java.util.Collections;
import java.util.List;
import java.util.SortedMap;

@Getter
public final class RaidSettings {

    @ConfigValue(value = "raid-reports.enabled", file = "factions.yml")
    private boolean reportsEnabled = true;

    @ConfigValue(value = "raid-reports.role", file = "factions.yml")
    private String reportRole = "recruit";

    @ConfigValue(value = "raid-reports.include-alts", file = "factions.yml")
    private boolean reportAlts = false;

    @ConfigValue(value = "raid-reports.history-limit", file = "factions.yml")
    private int reportLimit = 25;

    @ConfigValue(value = "raid-reports.participants-limit", file = "factions.yml")
    private int participantLimit = 100;

    @ConfigValue(value = "raid-reports.pvp", file = "factions.yml")
    private boolean reportPvp = true;

    @ConfigValue(value = "raid-reports.confirm-breaches", file = "factions.yml")
    private boolean confirmBreaches = true;

    @ConfigValue(value = "raid-reports.pressure-hits", file = "factions.yml")
    private int pressureHits = 50;

    @ConfigValue(value = "raid-reports.gateway", file = "factions.yml")
    private boolean reportsGateway = false;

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

    public void validateReports() {
        if (Role.fromString(reportRole) == null || reportLimit < 1 || reportLimit > 100
                || participantLimit < 1 || participantLimit > 250 || pressureHits < 0) {
            throw new IllegalArgumentException("Invalid raid report role or limits");
        }
    }

    public int getDefaultPhase() {
        // Existing raids still need their duration while starts and renewals are disabled.
        return phases.isEmpty() ? 0 : phases.lastKey();
    }
}
