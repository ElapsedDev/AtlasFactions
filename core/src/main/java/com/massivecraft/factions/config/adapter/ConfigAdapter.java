package com.massivecraft.factions.config.adapter;

import com.massivecraft.factions.FactionsPlugin;
import org.bukkit.configuration.file.FileConfiguration;

import java.lang.reflect.Field;

public interface ConfigAdapter {

    Object read(
            FactionsPlugin plugin,
            FileConfiguration config,
            Field field,
            String path,
            Object defaultValue
    );
}
