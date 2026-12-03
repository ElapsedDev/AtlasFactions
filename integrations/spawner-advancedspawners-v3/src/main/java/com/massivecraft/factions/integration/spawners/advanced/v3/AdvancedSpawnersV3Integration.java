package com.massivecraft.factions.integration.spawners.advanced.v3;

import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.spawners.SpawnerIntegration;
import gcspawners.ASAPI;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.plugin.Plugin;

import java.util.Objects;

public final class AdvancedSpawnersV3Integration implements SpawnerIntegration {

    private final Plugin plugin;
    private final String dependencyVersion;

    public AdvancedSpawnersV3Integration(Object dependency, String dependencyVersion) {
        if (!(dependency instanceof Plugin)) {
            throw new IntegrationException("Detected AdvancedSpawners plugin has an incompatible main class");
        }

        this.plugin = (Plugin) dependency;
        this.dependencyVersion = Objects.requireNonNull(dependencyVersion, "dependencyVersion");
    }

    @Override
    public String getId() {
        return "advancedspawners-v1-v3";
    }

    @Override
    public int getSpawnerStackCount(Location location) {
        return ASAPI.getSpawnerAmount(location);
    }

    @Override
    public int getSpawnerStackCount(Block block) {
        return ASAPI.getSpawnerAmount(block);
    }

    @Override
    public String getIntegrationName() {
        return plugin.getName() + " " + dependencyVersion;
    }
}
