package com.massivecraft.factions.config.adapter;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.structure.FactionPhase;
import com.massivecraft.factions.structure.FactionRestriction;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

public final class PhaseAdapter implements ConfigAdapter {

    @Override
    public Object read(
            FactionsPlugin plugin,
            FileConfiguration config,
            Field field,
            String path,
            Object defaultValue
    ) {
        SortedMap<Integer, FactionPhase> phases = new TreeMap<>();
        ConfigurationSection section = config.getConfigurationSection(path);
        if (section == null) return Collections.emptySortedMap();

        for (String key : section.getKeys(false)) {
            String phasePath = path + '.' + key;

            try {
                int minutes = Integer.parseInt(key);
                if (minutes <= 0 || !config.isConfigurationSection(phasePath)) {
                    plugin.getLogger().warning("Ignoring invalid raid phase at " + phasePath);
                    continue;
                }
                Set<FactionRestriction> restrictions = EnumSet.noneOf(FactionRestriction.class);

                for (String action : config.getStringList(phasePath + ".restrictions")) {
                    try {
                        restrictions.add(FactionRestriction.valueOf(action.toUpperCase(Locale.ROOT)));
                    } catch (IllegalArgumentException exception) {
                        warn(plugin, phasePath + ".restrictions." + action, exception);
                    }
                }

                phases.put(
                        minutes,
                        new FactionPhase(
                                config.getString(phasePath + ".phase-name", key),
                                Collections.unmodifiableSet(restrictions)
                        )
                );
            } catch (NumberFormatException exception) {
                warn(plugin, phasePath, exception);
            }
        }

        return Collections.unmodifiableSortedMap(phases);
    }

    private void warn(FactionsPlugin plugin, String path, RuntimeException exception) {
        String reason = exception.getMessage() == null ? "unsupported value" : exception.getMessage();
        plugin.getLogger().warning("Ignoring invalid configuration at " + path + ": " + reason);
    }
}
