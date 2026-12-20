package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.structure.Role;
import lombok.Getter;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Getter
public final class RecruitmentSettings {

    @ConfigValue(value = "recruitment.enabled", file = "factions.yml")
    private boolean enabled = true;

    @ConfigValue(value = "recruitment.profiles", file = "factions.yml")
    private boolean profiles = true;

    @ConfigValue(value = "recruitment.listings", file = "factions.yml")
    private boolean listings = true;

    @ConfigValue(value = "recruitment.applications", file = "factions.yml")
    private boolean applications = true;

    @ConfigValue(value = "recruitment.statistics", file = "factions.yml")
    private boolean statistics = true;

    @ConfigValue(value = "recruitment.notes", file = "factions.yml")
    private boolean notes = true;

    @ConfigValue(value = "recruitment.notifications", file = "factions.yml")
    private boolean notifications = true;

    @ConfigValue(value = "recruitment.gateway", file = "factions.yml")
    private boolean gateway = false;

    @ConfigValue(value = "recruitment.manage-role", file = "factions.yml")
    private String manageRole = "moderator";

    @ConfigValue(value = "recruitment.listing-hours", file = "factions.yml")
    private int listingHours = 72;

    @ConfigValue(value = "recruitment.application-hours", file = "factions.yml")
    private int applicationHours = 48;

    @ConfigValue(value = "recruitment.publish-cooldown-seconds", file = "factions.yml")
    private int publishCooldown = 300;

    @ConfigValue(value = "recruitment.apply-cooldown-seconds", file = "factions.yml")
    private int applyCooldown = 60;

    @ConfigValue(value = "recruitment.max-pending", file = "factions.yml")
    private int maxPending = 5;

    @ConfigValue(value = "recruitment.inbox-limit", file = "factions.yml")
    private int inboxLimit = 50;

    @ConfigValue(value = "recruitment.history-limit", file = "factions.yml")
    private int historyLimit = 20;

    @ConfigValue(value = "recruitment.text-limit", file = "factions.yml")
    private int textLimit = 96;

    @ConfigValue(value = "recruitment.roles", file = "factions.yml")
    private List<String> roles = Arrays.asList("Cannoner", "Base Builder", "PvPer", "Wall Checker", "Grinder", "Redstone Engineer", "Raid Leader", "General Member");

    @ConfigValue(value = "recruitment.regions", file = "factions.yml")
    private List<String> regions = Arrays.asList("NA", "EU", "SA", "OCE", "Asia", "Africa", "Global");

    @ConfigValue(value = "recruitment.schedules", file = "factions.yml")
    private List<String> schedules = Arrays.asList("Weekdays", "Weekends", "Daily", "Evenings", "Flexible");

    @ConfigValue(value = "recruitment.experience", file = "factions.yml")
    private List<String> experience = Arrays.asList("New", "Casual", "Experienced", "Competitive");

    @ConfigValue(value = "recruitment.time-zones", file = "factions.yml")
    private List<String> timeZones = Arrays.asList("UTC-8", "UTC-5", "UTC", "UTC+1", "UTC+8", "UTC+10");

    @ConfigValue(value = "recruitment.questions", file = "factions.yml")
    private List<String> questions = Arrays.asList("Which role do you prefer?", "When can you play?");

    public boolean playersEnabled() {
        return enabled && profiles;
    }

    public boolean factionsEnabled() {
        return enabled && listings;
    }

    public boolean applicationsEnabled() {
        return factionsEnabled() && applications;
    }

    public void validate() {
        if (Role.fromString(manageRole) == null || listingHours < 1 || listingHours > 720
                || applicationHours < 1 || applicationHours > 720 || publishCooldown < 0 || applyCooldown < 0
                || publishCooldown > 86400 || applyCooldown > 86400 || maxPending < 1 || maxPending > 10
                || historyLimit < maxPending || historyLimit > 50 || inboxLimit < 1 || inboxLimit > 200
                || textLimit < 1 || textLimit > 160 || questions.size() > 4) {
            throw new IllegalArgumentException("Invalid recruitment role, duration or limit");
        }
        for (List<String> options : Arrays.asList(roles, regions, schedules, experience, timeZones)) {
            Set<String> distinct = new HashSet<>();
            if (options.isEmpty() || options.size() > 24) throw new IllegalArgumentException("Provide 1-24 choices");
            for (String value : options) {
                if (!value.matches("[A-Za-z0-9][A-Za-z0-9 +:._-]{0,31}") || !value.trim().equals(value)
                        || !distinct.add(value.toLowerCase(Locale.ROOT))) {
                    throw new IllegalArgumentException("Invalid or duplicate recruitment choice");
                }
            }
        }
        for (String question : questions) {
            if (question.trim().isEmpty() || question.length() > 100 || question.contains("|")) {
                throw new IllegalArgumentException("Invalid recruitment question");
            }
        }
    }
}
