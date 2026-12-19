package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.adapter.ConfigAdapter;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.structure.Role;
import lombok.Getter;
import lombok.Value;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Field;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

@Getter
public final class ProgressionSettings {

    private static final Pattern ID = Pattern.compile("[a-zA-Z0-9_-]{1,48}");

    private final RewardSettings rewards;
    private final boolean levelsEnabled;
    private final boolean questsEnabled;
    private final boolean includeAlts;
    private final boolean announcements;
    private final boolean gateway;
    private final Role levelRole;
    private final Role questRole;
    private final ZoneId zone;
    private final String season;
    private final long victimCooldown;
    private final int streakBonus;
    private final int streakLimit;
    private final Map<ProgressSource, Source> sources;
    private final List<Level> levels;
    private final List<Quest> quests;

    public ProgressionSettings(ConfigurationSection config) {
        boolean enabled = config.getBoolean("enabled");
        levelsEnabled = enabled && config.getBoolean("levels-enabled");
        questsEnabled = enabled && config.getBoolean("quests-enabled");
        includeAlts = config.getBoolean("include-alts");
        announcements = config.getBoolean("announcements");
        gateway = config.getBoolean("gateway");
        levelRole = Role.fromString(config.getString("level-role", ""));
        questRole = Role.fromString(config.getString("quest-role", ""));
        zone = ZoneId.of(config.getString("time-zone", "UTC"));
        season = config.getString("season", "");
        if (levelRole == null || questRole == null || !validId(season)) {
            throw new IllegalArgumentException("Invalid progression season or minimum role");
        }
        Map<String, Object> values = config.getValues(false);
        victimCooldown = TimeUnit.SECONDS.toMillis(number(values, "repeat-victim-seconds", 0, 86400));
        streakBonus = number(values, "streak-bonus-xp", 0, 100000);
        streakLimit = number(values, "streak-bonus-limit", 0, 100);
        Map<ProgressSource, Source> rules = new EnumMap<>(ProgressSource.class);
        for (Map<?, ?> row : rows(config, "sources")) {
            ProgressSource source = ProgressSource.parse(text(row, "source"));
            Source rule = new Source(number(row, "xp", 0, 100000), number(row, "daily-limit", 1, 1000000),
                    TimeUnit.SECONDS.toMillis(number(row, "cooldown-seconds", 0, 86400)));
            if (rules.put(source, rule) != null) throw new IllegalArgumentException("Duplicate progression source");
        }
        sources = Collections.unmodifiableMap(rules);

        List<Level> tiers = new ArrayList<>();
        int previous = 0;
        for (Map<?, ?> row : rows(config, "levels")) {
            int xp = number(row, "xp", 1, Integer.MAX_VALUE);
            if (xp <= previous) throw new IllegalArgumentException("Level XP thresholds must increase");
            previous = xp;
            tiers.add(new Level(text(row, "name"), xp, number(row, "points", 0, 1000000)));
        }
        levels = Collections.unmodifiableList(tiers);

        List<Quest> objectives = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (Map<?, ?> row : rows(config, "quests")) {
            String id = text(row, "id");
            String period = text(row, "period");
            ProgressSource source = ProgressSource.parse(text(row, "source"));
            int minimum = number(row, "minimum-level", 0, levelsEnabled && questsEnabled ? tiers.size() : 100);
            if (!validId(id) || !ids.add(id) || !("daily".equals(period) || "weekly".equals(period))
                    || (questsEnabled && !rules.containsKey(source))) {
                throw new IllegalArgumentException("Invalid quest ID, period or source for " + id);
            }
            objectives.add(new Quest(id, text(row, "name"), "weekly".equals(period), source,
                    number(row, "target", 1, 10000000), minimum, number(row, "xp", 0, 10000000),
                    number(row, "points", 0, 1000000)));
        }
        quests = Collections.unmodifiableList(objectives);
        rewards = new RewardSettings(config, enabled, this);
        if ((levelsEnabled && tiers.isEmpty()) || (questsEnabled && objectives.isEmpty())) {
            throw new IllegalArgumentException("An enabled progression feature needs at least one entry");
        }
    }

    public boolean enabled() {
        return levelsEnabled || questsEnabled || rewards.isAchievementsEnabled() || rewards.isPerksEnabled();
    }

    public int level(long xp) {
        if (!levelsEnabled) return 0;
        int level = 0;
        while (level < levels.size() && xp >= levels.get(level).xp) level++;
        return level;
    }

    public static boolean validId(String id) {
        return id != null && ID.matcher(id).matches();
    }

    static List<Map<?, ?>> rows(ConfigurationSection config, String path) {
        List<?> entries = config.getList(path);
        if (entries == null || entries.size() > 100) {
            throw new IllegalArgumentException("Expected up to 100 entries for " + path);
        }
        List<Map<?, ?>> result = new ArrayList<>();
        for (Object entry : entries) {
            if (!(entry instanceof Map)) throw new IllegalArgumentException("Expected a map in " + path);
            result.add((Map<?, ?>) entry);
        }
        return result;
    }

    static String text(Map<?, ?> row, String key) {
        Object raw = row.get(key);
        if (!(raw instanceof String) || ((String) raw).trim().isEmpty() || ((String) raw).length() > 64
                || ((String) raw).chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid progression " + key);
        }
        return (String) raw;
    }

    static int number(Map<?, ?> row, String key, int min, int max) {
        Object value = row.get(key);
        if (!(value instanceof Integer) || (int) value < min || (int) value > max) {
            throw new IllegalArgumentException("Expected " + key + " between " + min + " and " + max);
        }
        return (int) value;
    }

    @Value
    public static class Source {
        int xp;
        int dailyLimit;
        long cooldown;
    }

    @Value
    public static class Level {
        String name;
        int xp;
        int points;
    }

    @Value
    public static class Quest {
        String id;
        String name;
        boolean weekly;
        ProgressSource source;
        int target;
        int minimumLevel;
        int xp;
        int points;
    }

    public static final class Adapter implements ConfigAdapter {
        @Override
        public Object read(FactionsPlugin plugin, FileConfiguration config, Field field, String path, Object defaultValue) {
            return new ProgressionSettings(config.getConfigurationSection(path));
        }
    }
}
