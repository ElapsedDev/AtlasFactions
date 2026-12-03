package com.massivecraft.factions.integration.spawners.factionskore.v0;

import com.golfing8.kore.FactionsKore;
import com.golfing8.kore.expansionstacker.features.SpawnerStackingFeature;
import com.golfing8.kore.object.StackedSpawner;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.spawners.SpawnerIntegration;
import org.bukkit.Location;
import org.bukkit.block.Block;

import java.util.Objects;

public final class FactionsKoreV0Integration implements SpawnerIntegration {

    private final FactionsKore plugin;
    private final SpawnerStackingFeature spawnerFeature;
    private final String dependencyVersion;

    public FactionsKoreV0Integration(Object dependency, String dependencyVersion) {
        if (!(dependency instanceof FactionsKore)) {
            throw new IntegrationException("Detected FactionsKore plugin has an incompatible main class");
        }

        this.plugin = (FactionsKore) dependency;
        this.dependencyVersion = Objects.requireNonNull(dependencyVersion, "dependencyVersion");
        this.spawnerFeature = plugin.getFeature(SpawnerStackingFeature.class);
        if (spawnerFeature == null) {
            throw new IntegrationException("FactionsKore has no initialized spawner-stacking feature");
        }
    }

    @Override
    public String getId() {
        return "factionskore-v0";
    }

    @Override
    public int getSpawnerStackCount(Location location) {
        StackedSpawner spawner = spawnerFeature.getStackedSpawner(location);
        return spawner == null ? 1 : spawner.getStackSize();
    }

    @Override
    public int getSpawnerStackCount(Block block) {
        if (block == null) return 1;
        return getSpawnerStackCount(block.getLocation());
    }

    @Override
    public String getIntegrationName() {
        return plugin.getName() + " " + dependencyVersion;
    }
}
