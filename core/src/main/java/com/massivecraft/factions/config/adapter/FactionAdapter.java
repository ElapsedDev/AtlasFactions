package com.massivecraft.factions.config.adapter;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.util.MaterialResolver;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class FactionAdapter {

    private FactionAdapter() {}

    public static final class WarpIcons implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            Set<ItemStack> icons = new LinkedHashSet<>();

            for (String value : config.getStringList(path)) {
                String[] data = value.split(":", 2);

                try {
                    byte legacyData = data.length == 2 ? Byte.parseByte(data[1]) : 0;
                    icons.add(MaterialResolver.createItem(data[0], 1, legacyData));
                } catch (RuntimeException exception) {
                    warn(plugin, path + '.' + value, exception);
                }
            }

            return Collections.unmodifiableSet(icons);
        }
    }

    public static final class PermissionPage implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return 0;

            int visibleItems = 0;

            for (String key : section.getKeys(false)) {
                if (section.getInt(key + ".slot", -1) >= 0) visibleItems++;
            }

            return visibleItems / 16;
        }
    }

    public static final class ValidEntityTypes implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            Set<EntityType> entityTypes = EnumSet.noneOf(EntityType.class);

            for (String value : config.getStringList(path)) {
                try {
                    entityTypes.add(EntityType.valueOf(value.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException exception) {
                    warn(plugin, path + '.' + value, exception);
                }
            }

            return Collections.unmodifiableSet(entityTypes);
        }
    }

    public static final class StringListMap implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            ConfigurationSection section = config.getConfigurationSection(path);
            if (section == null) return Collections.emptyMap();

            Map<String, List<String>> values = new LinkedHashMap<>();
            for (String key : section.getKeys(false)) {
                values.put(key, Collections.unmodifiableList(config.getStringList(path + '.' + key)));
            }
            return Collections.unmodifiableMap(values);
        }
    }

    private static void warn(FactionsPlugin plugin, String path, RuntimeException exception) {
        String reason = exception.getMessage() == null ? "unsupported value" : exception.getMessage();
        plugin.getLogger().warning("Ignoring invalid configuration at " + path + ": " + reason);
    }
}
