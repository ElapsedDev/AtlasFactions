package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.adapter.ConfigAdapter;
import com.massivecraft.factions.config.adapter.MenuAdapter;
import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.modules.coordination.Alert;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Getter
public final class CoordinationSettings {

    @ConfigValue(value = "coordination.enabled", file = "factions.yml")
    private boolean enabled = true;

    @ConfigValue(value = "coordination.include-alts", file = "factions.yml")
    private boolean includeAlts = false;

    @ConfigValue(value = "coordination.history-limit", file = "factions.yml")
    private int historyLimit = 50;

    @ConfigValue(value = "coordination.max-length", file = "factions.yml")
    private int maxLength = 120;

    @ConfigValue(value = "coordination.custom-messages", file = "factions.yml")
    private boolean customMessages = true;

    @ConfigValue(value = "coordination.raid-start-alerts", file = "factions.yml")
    private boolean raidStartAlerts = false;

    @ConfigValue(value = "coordination.titles", file = "factions.yml")
    private boolean titles = true;

    @ConfigValue(value = "coordination.alert-sound", file = "factions.yml")
    private String alertSound = "";

    @ConfigValue(value = "coordination.panic-sound", file = "factions.yml")
    private String panicSound = "";

    @ConfigValue(value = "coordination.rally-seconds", file = "factions.yml")
    private int rallySeconds = 300;

    @ConfigValue(value = "coordination.ping-seconds", file = "factions.yml")
    private int pingSeconds = 15;

    @ConfigValue(value = "coordination.clickable-coordinates", file = "factions.yml")
    private boolean clickableCoordinates = true;

    @ConfigValue(value = "coordination.action-bar", file = "factions.yml")
    private boolean actionBar = true;

    @ConfigValue(value = "coordination.compass", file = "factions.yml")
    private boolean compass = false;

    @ConfigValue(value = "coordination.presets", file = "factions.yml",
            adapter = MenuAdapter.Labels.class, writeDefault = false)
    private Map<String, String> presets = Collections.emptyMap();

    @ConfigValue(value = "coordination.commands", file = "factions.yml",
            adapter = RulesAdapter.class, writeDefault = false)
    private Map<Permission, Rule> rules = Collections.emptyMap();

    public void validate(boolean canRestoreCompass) {
        // A region-owned player may never get another entity tick after the plugin is disabled.
        compass = compass && canRestoreCompass;
        if (historyLimit < 1 || historyLimit > Alert.MAX_HISTORY || maxLength < 1 || maxLength > Alert.MAX_LENGTH
                || rallySeconds < 1 || rallySeconds > 86400 || pingSeconds < 1 || pingSeconds > 86400) {
            throw new IllegalArgumentException("Invalid coordination history size, message length or marker lifetime.");
        }
        if (!validSound(alertSound) || !validSound(panicSound)) {
            throw new IllegalArgumentException("Use a sound identifier such as block.note_block.pling or an empty string.");
        }
        for (Map.Entry<String, String> preset : presets.entrySet()) {
            if (!preset.getKey().matches("[a-z0-9_-]+") || !Alert.validText(preset.getValue())) {
                throw new IllegalArgumentException("Invalid alert preset " + preset.getKey());
            }
        }
    }

    private boolean validSound(String sound) {
        return sound.isEmpty() || sound.matches("([a-z0-9_.-]+:)?[a-z0-9_./-]+");
    }

    public boolean available(Permission permission) {
        Rule rule = rules.get(permission);
        if (!enabled || rule == null || !rule.enabled) return false;
        if (permission == Permission.ALERT || permission == Permission.PANIC) return rules.get(Permission.ALERTS).enabled;
        if (permission == Permission.RALLY_SET || permission == Permission.RALLY_CLEAR || permission == Permission.PING) {
            return rules.get(Permission.RALLY).enabled;
        }
        return true;
    }

    @Getter
    public static final class Rule {
        private final boolean enabled;
        private final Role role;
        private final long cooldown;

        private Rule(ConfigurationSection section) {
            if (section == null || !section.isBoolean("enabled") || !section.isString("role")) {
                throw new IllegalArgumentException("Expected a coordination command with enabled and role settings.");
            }
            enabled = section.getBoolean("enabled");
            role = Role.fromString(section.getString("role"));
            int seconds = section.getInt("cooldown-seconds", 0);
            if (role == null || seconds < 0 || seconds > 86400
                    || (section.isSet("cooldown-seconds") && !section.isInt("cooldown-seconds"))) {
                throw new IllegalArgumentException("Invalid role or cooldown at " + section.getCurrentPath());
            }
            cooldown = TimeUnit.SECONDS.toMillis(seconds);
        }
    }

    public static final class RulesAdapter implements ConfigAdapter {
        @Override
        public Object read(FactionsPlugin plugin, FileConfiguration config, Field field, String path, Object defaultValue) {
            Map<Permission, Rule> rules = new EnumMap<>(Permission.class);
            for (Permission permission : new Permission[]{
                    Permission.ALERT, Permission.PANIC, Permission.ALERTS, Permission.ALERTS_SETTINGS,
                    Permission.RALLY, Permission.RALLY_SET, Permission.RALLY_CLEAR, Permission.PING, Permission.DEFENSE}) {
                String key = permission.name().toLowerCase(Locale.ROOT).replace('_', '-');
                rules.put(permission, new Rule(config.getConfigurationSection(path + "." + key)));
            }
            return Collections.unmodifiableMap(rules);
        }
    }
}
