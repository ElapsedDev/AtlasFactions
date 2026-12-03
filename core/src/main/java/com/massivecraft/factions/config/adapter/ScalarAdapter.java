package com.massivecraft.factions.config.adapter;

import com.massivecraft.factions.FactionsPlugin;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ScalarAdapter implements ConfigAdapter {

    @Override
    public Object read(
            FactionsPlugin plugin,
            FileConfiguration config,
            Field field,
            String path,
            Object defaultValue
    ) {
        Class<?> type = field.getType();

        if (type == String.class) return config.getString(path, (String) defaultValue);
        if (type == boolean.class || type == Boolean.class) {
            return config.getBoolean(path, (Boolean) defaultValue);
        }
        if (type == int.class || type == Integer.class) return config.getInt(path, (Integer) defaultValue);
        if (type == long.class || type == Long.class) return config.getLong(path, (Long) defaultValue);
        if (type == double.class || type == Double.class) {
            return config.getDouble(path, (Double) defaultValue);
        }
        if (List.class.isAssignableFrom(type)) {
            return Collections.unmodifiableList(new ArrayList<>(config.getStringList(path)));
        }

        throw new IllegalArgumentException(
                "Unsupported @ConfigValue type " + type.getSimpleName() + " on " + field.getName() + '.'
        );
    }
}
