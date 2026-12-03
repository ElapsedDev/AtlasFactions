package com.massivecraft.factions.config;

import com.massivecraft.factions.FactionsPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public final class ConfigurationTestFiles {

    private ConfigurationTestFiles() {}

    public static void set(FactionsPlugin plugin, String fileName, String path, Object value) {
        File file = new File(plugin.getDataFolder(), fileName);
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        config.set(path, value);

        try {
            config.save(file);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to update test configuration " + fileName + '.', exception);
        }
    }
}
