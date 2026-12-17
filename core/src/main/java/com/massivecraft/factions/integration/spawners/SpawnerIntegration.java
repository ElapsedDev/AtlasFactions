package com.massivecraft.factions.integration.spawners;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.Location;
import org.bukkit.block.Block;

public interface SpawnerIntegration extends IntegrationAdapter {

    int getSpawnerStackCount(Location location);

    int getSpawnerStackCount(Block block);

    /** Valuation must distinguish an unreadable stack from a measured single spawner. */
    default int readStackCountForScan(Location location) {
        int count = getSpawnerStackCount(location);
        if (count < 1) throw new IllegalStateException("Invalid spawner count from " + getId());
        return count;
    }

    String getIntegrationName();

    @Override
    default String getName() {
        return getIntegrationName();
    }
}
