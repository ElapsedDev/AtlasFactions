package com.massivecraft.factions.config.adapter;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.elapsed.objects.ItemValue;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.util.ItemFingerprint;
import com.massivecraft.factions.util.MaterialResolver;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class FactionTopAdapter {

    private FactionTopAdapter() {}

    public static final class SpawnerValues implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            EnumMap<EntityType, Double> values = new EnumMap<>(EntityType.class);
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyMap();

            for (String key : section.getKeys(false)) {
                try {
                    values.put(EntityType.valueOf(key.toUpperCase(Locale.ROOT)), section.getDouble(key));
                } catch (IllegalArgumentException exception) {
                    warn(plugin, path + '.' + key, exception);
                }
            }

            return Collections.unmodifiableMap(values);
        }
    }

    public static final class BlockValues implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            EnumMap<Material, Double> values = new EnumMap<>(Material.class);
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyMap();

            for (String key : section.getKeys(false)) {
                values.put(MaterialResolver.resolve(key, 0), section.getDouble(key));
            }

            return Collections.unmodifiableMap(values);
        }
    }

    public static final class ItemValues implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            Map<String, ItemValue> values = new HashMap<>();
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyMap();

            for (String key : section.getKeys(false)) {
                String itemPath = path + '.' + key;

                try {
                    ItemStack item = ItemLibrary.createTransient(config.getConfigurationSection(itemPath));
                    String serialized = ItemFingerprint.of(item);
                    values.put(
                            serialized,
                            new ItemValue(
                                    config.getString(itemPath + ".id", key),
                                    serialized,
                                    config.getDouble(itemPath + ".cost")
                            )
                    );
                } catch (RuntimeException exception) {
                    warn(plugin, itemPath, exception);
                }
            }

            return Collections.unmodifiableMap(values);
        }
    }

    private static void warn(FactionsPlugin plugin, String path, RuntimeException exception) {
        String reason = exception.getMessage() == null ? "unsupported value" : exception.getMessage();
        plugin.getLogger().warning("Ignoring invalid configuration at " + path + ": " + reason);
    }
}
