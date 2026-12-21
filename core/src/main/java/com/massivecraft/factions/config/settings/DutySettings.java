package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.structure.Role;
import lombok.Getter;

@Getter
public final class DutySettings {

    @ConfigValue(value = "duties.enabled", file = "factions.yml")
    private boolean enabled = true;

    @ConfigValue(value = "duties.attendance", file = "factions.yml")
    private boolean attendance = true;

    @ConfigValue(value = "duties.groups", file = "factions.yml")
    private boolean groups = true;

    @ConfigValue(value = "duties.rotations", file = "factions.yml")
    private boolean rotations = true;

    @ConfigValue(value = "duties.tracking", file = "factions.yml")
    private boolean tracking = true;

    @ConfigValue(value = "duties.events", file = "factions.yml")
    private boolean events = true;

    @ConfigValue(value = "duties.gateway", file = "factions.yml")
    private boolean gateway = false;

    @ConfigValue(value = "duties.rewards", file = "factions.yml")
    private boolean rewards = false;

    @ConfigValue(value = "duties.manage-role", file = "factions.yml")
    private String manageRole = "moderator";

    @ConfigValue(value = "duties.report-role", file = "factions.yml")
    private String reportRole = "moderator";

    @ConfigValue(value = "duties.max-entries", file = "factions.yml")
    private int maxEntries = 1024;

    @ConfigValue(value = "duties.history-days", file = "factions.yml")
    private int historyDays = 28;

    @ConfigValue(value = "duties.max-shifts", file = "factions.yml")
    private int maxShifts = 48;

    @ConfigValue(value = "duties.max-minutes", file = "factions.yml")
    private int maxMinutes = 10080;

    @ConfigValue(value = "duties.reminder-minutes", file = "factions.yml")
    private int reminderMinutes = 10;

    @ConfigValue(value = "duties.inactive-days", file = "factions.yml")
    private int inactiveDays = 0;

    public boolean reportsEnabled() {
        return enabled && attendance;
    }

    public boolean eventsEnabled() {
        return reportsEnabled() && events;
    }

    public void validate() {
        if (Role.fromString(manageRole) == null || Role.fromString(reportRole) == null
                || maxEntries < 1 || maxEntries > 4096 || historyDays < 7 || historyDays > 90
                || maxShifts < 1 || maxShifts > 168 || maxMinutes < 1 || maxMinutes > 43200
                || reminderMinutes < 0 || reminderMinutes > 1440 || inactiveDays < 0 || inactiveDays > 365) {
            throw new IllegalArgumentException("Invalid duty limits or minimum roles");
        }
    }
}
