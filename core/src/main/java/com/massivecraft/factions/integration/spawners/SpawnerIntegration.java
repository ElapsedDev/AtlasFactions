package com.massivecraft.factions.integration.spawners;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.Location;
import org.bukkit.block.Block;

public interface SpawnerIntegration extends IntegrationAdapter {

    int getSpawnerStackCount(Location location);

    int getSpawnerStackCount(Block block);

    String getIntegrationName();

    @Override
    default String getName() {
        return getIntegrationName();
    }
}
