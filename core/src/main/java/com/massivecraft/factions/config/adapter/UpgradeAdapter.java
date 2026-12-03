package com.massivecraft.factions.config.adapter;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.modules.upgrades.FactionUpgrade;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class UpgradeAdapter implements ConfigAdapter {

    @Override
    public Object read(
            FactionsPlugin plugin,
            FileConfiguration config,
            Field field,
            String path,
            Object defaultValue
    ) {
        EnumMap<UpgradeType, Map<Integer, FactionUpgrade>> upgrades = new EnumMap<>(UpgradeType.class);
        loadGroup(plugin, config, upgrades, path + ".multipliers", true);
        loadGroup(plugin, config, upgrades, path + ".expansions", false);
        return Collections.unmodifiableMap(upgrades);
    }

    private void loadGroup(
            FactionsPlugin plugin,
            FileConfiguration config,
            Map<UpgradeType, Map<Integer, FactionUpgrade>> upgrades,
            String groupPath,
            boolean multiplier
    ) {
        ConfigurationSection group = config.getConfigurationSection(groupPath);
        if (group == null) return;

        for (String typeName : group.getKeys(false)) {
            String levelsPath = groupPath + '.' + typeName + ".levels";
            ConfigurationSection levels = config.getConfigurationSection(levelsPath);
            if (levels == null) continue;

            try {
                UpgradeType type = UpgradeType.valueOf(typeName.toUpperCase(Locale.ROOT));
                Map<Integer, FactionUpgrade> loadedLevels = new HashMap<>();

                for (String levelName : levels.getKeys(false)) {
                    String levelPath = levelsPath + '.' + levelName;

                    try {
                        int level = Integer.parseInt(levelName);
                        FactionUpgrade upgrade = multiplier
                                ? new FactionUpgrade(
                                        level,
                                        config.getDouble(levelPath + ".chance"),
                                        config.getDouble(levelPath + ".multiplier"),
                                        config.getInt(levelPath + ".cost")
                                )
                                : new FactionUpgrade(
                                        level,
                                        config.getInt(levelPath + ".amount"),
                                        config.getInt(levelPath + ".cost")
                                );
                        loadedLevels.put(level, upgrade);
                    } catch (RuntimeException exception) {
                        warn(plugin, levelPath, exception);
                    }
                }

                upgrades.put(type, Collections.unmodifiableMap(loadedLevels));
            } catch (IllegalArgumentException exception) {
                warn(plugin, groupPath + '.' + typeName, exception);
            }
        }
    }

    private void warn(FactionsPlugin plugin, String path, RuntimeException exception) {
        String reason = exception.getMessage() == null ? "unsupported value" : exception.getMessage();
        plugin.getLogger().warning("Ignoring invalid configuration at " + path + ": " + reason);
    }
}
