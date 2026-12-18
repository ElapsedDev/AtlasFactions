package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.adapter.ConfigAdapter;
import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.structure.Role;
import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Field;
import java.util.concurrent.TimeUnit;

@Getter
public final class CheckSettings {

    @ConfigValue(value = "commands.check", file = "factions.yml")
    private boolean enabled = true;

    @ConfigValue(value = "commands.checks", file = "factions.yml")
    private boolean historyEnabled = true;

    @ConfigValue(value = "checks.rankings-enabled", file = "factions.yml")
    private boolean rankingsEnabled = true;

    @ConfigValue(value = "checks.history-limit", file = "factions.yml")
    private int historyLimit = 100;

    @ConfigValue(value = "checks.role", file = "factions.yml")
    private String role = "recruit";

    @ConfigValue(value = "checks.history-role", file = "factions.yml")
    private String historyRole = "recruit";

    @ConfigValue(value = "checks.rankings-role", file = "factions.yml")
    private String rankingsRole = "recruit";

    @ConfigValue(value = "buffer-checks.radius-chunks", file = "factions.yml")
    private int bufferRadius = 10;

    @ConfigValue(value = "wall-checks", file = "factions.yml", adapter = RulesAdapter.class, writeDefault = false)
    private Rules walls;

    @ConfigValue(value = "buffer-checks", file = "factions.yml", adapter = RulesAdapter.class, writeDefault = false)
    private Rules buffers;

    public void validate() {
        if (historyLimit < 1 || historyLimit > 1000 || bufferRadius < 1 || bufferRadius > 1000) {
            throw new IllegalArgumentException("Check history limit and buffer radius must be between 1 and 1000.");
        }
        if (Role.fromString(role) == null || Role.fromString(historyRole) == null || Role.fromString(rankingsRole) == null) {
            throw new IllegalArgumentException("Specify valid faction roles for defense checks.");
        }
    }

    @Getter
    public static final class Rules {
        private final boolean enabled;
        private final boolean requireLocation;
        private final boolean pauseDuringGrace;
        private final boolean pauseDuringShield;
        private final boolean notifyOverdue;
        private final long interval;
        private final long reminder;
        private final long cooldown;

        private Rules(ConfigurationSection section) {
            enabled = flag(section, "enabled");
            requireLocation = flag(section, "require-location");
            pauseDuringGrace = flag(section, "pause-during-grace");
            pauseDuringShield = flag(section, "pause-during-shield");
            notifyOverdue = flag(section, "notify-overdue");
            int minutes = number(section, "interval-minutes");
            int warning = number(section, "reminder-minutes");
            int seconds = number(section, "cooldown-seconds");
            if (minutes < 1 || minutes > 10080 || warning < 0 || warning >= minutes
                    || seconds < 1 || seconds > minutes * 60) {
                throw new IllegalArgumentException("Use an interval of 1–10080 minutes, an earlier reminder "
                        + "(0 disables it) and a positive cooldown no longer than the interval.");
            }
            interval = TimeUnit.MINUTES.toMillis(minutes);
            reminder = TimeUnit.MINUTES.toMillis(warning);
            cooldown = TimeUnit.SECONDS.toMillis(seconds);
        }

        private static boolean flag(ConfigurationSection section, String key) {
            if (!section.isBoolean(key)) throw new IllegalArgumentException("Expected a boolean for " + key);
            return section.getBoolean(key);
        }

        private static int number(ConfigurationSection section, String key) {
            if (!section.isInt(key)) throw new IllegalArgumentException("Expected an integer for " + key);
            return section.getInt(key);
        }
    }

    public static final class RulesAdapter implements ConfigAdapter {
        @Override
        public Object read(FactionsPlugin plugin, FileConfiguration config, Field field, String path, Object defaultValue) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) throw new IllegalArgumentException("Missing check settings for " + path);
            return new Rules(section);
        }
    }
}
