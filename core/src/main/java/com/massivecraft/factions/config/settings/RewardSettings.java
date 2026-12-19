package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.structure.Role;
import lombok.Getter;
import lombok.Value;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static com.massivecraft.factions.config.settings.ProgressionSettings.number;
import static com.massivecraft.factions.config.settings.ProgressionSettings.rows;
import static com.massivecraft.factions.config.settings.ProgressionSettings.text;
import static com.massivecraft.factions.config.settings.ProgressionSettings.validId;

@Getter
public final class RewardSettings {

    private final boolean achievementsEnabled;
    private final boolean perksEnabled;
    private final boolean showcase;
    private final boolean raidLock;
    private final Role achievementRole;
    private final Role perkRole;
    private final Role manageRole;
    private final long changeCooldown;
    private final long topMaxGap;
    private final List<Integer> slots;
    private final Map<String, Achievement> achievements;
    private final Map<String, Perk> perks;

    public enum Effect {
        CHECK_XP, RAID_XP, QUEST_XP, DAILY_LIMIT, SHOP_DISCOUNT, WARPS, TRAVEL;

        public String key() {
            return name().toLowerCase(Locale.ROOT).replace('_', '-');
        }
    }

    @Value
    public static class Achievement {
        String id;
        String name;
        String tier;
        String source;
        int target;
        boolean permanent;
        boolean hidden;
        int xp;
        int points;
        String badge;
        String title;
        List<String> commands;
    }

    @Value
    public static class Perk {
        String id;
        String name;
        String category;
        int minimumLevel;
        String achievement;
        Effect effect;
        int bonus;
    }

    RewardSettings(ConfigurationSection config, boolean enabled, ProgressionSettings rules) {
        achievementsEnabled = enabled && config.getBoolean("achievements.enabled");
        perksEnabled = enabled && config.getBoolean("perks.enabled");
        showcase = config.getBoolean("achievements.showcase");
        raidLock = config.getBoolean("perks.raid-lock", true);
        achievementRole = Role.fromString(config.getString("achievements.role", "recruit"));
        perkRole = Role.fromString(config.getString("perks.role", "recruit"));
        manageRole = Role.fromString(config.getString("perks.manage-role", "leader"));
        if (achievementRole == null || perkRole == null || manageRole == null) {
            throw new IllegalArgumentException("Invalid achievement or perk role");
        }
        changeCooldown = seconds(config, "perks.change-cooldown-seconds", 86400, 0, 2592000);
        topMaxGap = seconds(config, "achievements.top-max-gap-seconds", 2700, 1, 86400);
        Map<String, Achievement> milestones = new LinkedHashMap<>();
        if (achievementsEnabled) {
            for (Map<?, ?> row : rows(config, "achievements.entries")) {
                String id = text(row, "id");
                String source = text(row, "source");
                if (!validId(id) || milestones.containsKey(id) || !validSource(source, rules)) {
                    throw new IllegalArgumentException("Invalid achievement ID or source for " + id);
                }
                milestones.put(id, new Achievement(id, text(row, "name"), text(row, "tier"), source,
                        number(row, "target", 1, 10000000), flag(row, "permanent"), flag(row, "hidden"),
                        number(row, "xp", 0, 10000000), number(row, "points", 0, 1000000),
                        optional(row, "badge"), optional(row, "title"), commands(row)));
            }
            if (milestones.isEmpty()) throw new IllegalArgumentException("Missing achievements");
        }
        achievements = Collections.unmodifiableMap(milestones);

        List<Integer> limits = new ArrayList<>();
        Map<String, Perk> choices = new LinkedHashMap<>();
        if (perksEnabled) {
            List<?> counts = config.getList("perks.slots");
            if (counts == null || counts.isEmpty() || counts.size() > 101) {
                throw new IllegalArgumentException("Expected perk slots starting at level zero");
            }
            for (Object count : counts) {
                if (!(count instanceof Integer) || (int) count < 0 || (int) count > Effect.values().length) {
                    throw new IllegalArgumentException("Invalid perk slot count");
                }
                limits.add((int) count);
            }
            for (Map<?, ?> row : rows(config, "perks.entries")) {
                String id = text(row, "id");
                String required = optional(row, "achievement");
                // Servers can replace or disable the achievement list independently. Missing gates stay locked.
                if (!validId(id) || choices.containsKey(id) || (!required.isEmpty() && !validId(required))) {
                    throw new IllegalArgumentException("Invalid perk ID or achievement for " + id);
                }
                Effect effect = Effect.valueOf(text(row, "effect").toUpperCase(Locale.ROOT).replace('-', '_'));
                int maximum = effect == Effect.WARPS ? 10 : effect == Effect.SHOP_DISCOUNT ? 90 : 100;
                choices.put(id, new Perk(id, text(row, "name"), text(row, "category"),
                        number(row, "minimum-level", 0, 100), required, effect, number(row, "bonus", 1, maximum)));
            }
            if (choices.isEmpty()) throw new IllegalArgumentException("Missing perks");
        }
        slots = Collections.unmodifiableList(limits);
        perks = Collections.unmodifiableMap(choices);
    }

    public int slotsAt(int level) {
        return slots.isEmpty() ? 0 : slots.get(Math.min(level, slots.size() - 1));
    }

    private static boolean validSource(String source, ProgressionSettings rules) {
        switch (source) {
            case "quests":
            case "quest-streak":
            case "level":
            case "contributors":
            case "top-minutes":
                return true;
            default:
                ProgressSource direct = ProgressSource.parse(source);
                return direct.key().equals(source) && rules.getSources().containsKey(direct);
        }
    }

    private static String optional(Map<?, ?> row, String key) {
        return row.containsKey(key) ? text(row, key) : "";
    }

    private static boolean flag(Map<?, ?> row, String key) {
        if (!row.containsKey(key)) return false;
        if (!(row.get(key) instanceof Boolean)) throw new IllegalArgumentException("Invalid achievement " + key);
        return (boolean) row.get(key);
    }

    private static long seconds(ConfigurationSection config, String path, int fallback, int min, int max) {
        Object value = config.get(path, fallback);
        return TimeUnit.SECONDS.toMillis(number(Collections.singletonMap(path, value), path, min, max));
    }

    private static List<String> commands(Map<?, ?> row) {
        if (!row.containsKey("commands")) return Collections.emptyList();
        Object raw = row.get("commands");
        if (!(raw instanceof List) || ((List<?>) raw).size() > 10) {
            throw new IllegalArgumentException("Expected up to ten achievement commands");
        }
        List<String> commands = new ArrayList<>();
        for (Object entry : (List<?>) raw) {
            if (!(entry instanceof String) || ((String) entry).length() > 256 || ((String) entry).trim().isEmpty()
                    || ((String) entry).chars().anyMatch(Character::isISOControl)) {
                throw new IllegalArgumentException("Invalid achievement command");
            }
            commands.add(((String) entry).trim());
        }
        return Collections.unmodifiableList(commands);
    }
}
