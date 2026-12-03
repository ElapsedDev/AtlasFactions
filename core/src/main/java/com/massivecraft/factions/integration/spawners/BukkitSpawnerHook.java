package com.massivecraft.factions.integration.spawners;

import org.bukkit.Location;
import org.bukkit.block.Block;

public class BukkitSpawnerHook implements SpawnerIntegration {

    @Override
    public String getId() {
        return "bukkit";
    }

    @Override
    public int getSpawnerStackCount(Location location) {
        return 1;
    }

    @Override
    public int getSpawnerStackCount(Block block) {
        return 1;
    }

    @Override
    public String getIntegrationName() {
        return "Bukkit";
    }
}
