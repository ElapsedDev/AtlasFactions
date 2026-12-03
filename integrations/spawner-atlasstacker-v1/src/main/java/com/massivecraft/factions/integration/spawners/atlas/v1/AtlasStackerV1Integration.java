package com.massivecraft.factions.integration.spawners.atlas.v1;

import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.spawners.SpawnerEventHandler;
import com.massivecraft.factions.integration.spawners.SpawnerIntegration;
import me.elapsed.plugin.mobstacker.api.MobStackerAPI;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.logging.Logger;

public final class AtlasStackerV1Integration implements SpawnerIntegration {

    private static final String EXPECTED_MAIN_CLASS = "me.elapsed.plugin.mobstacker.MobStacker";

    private final Plugin plugin;
    private final MobStackerAPI api;
    private final AtlasStackerV1Listener listener;
    private final String dependencyVersion;

    public AtlasStackerV1Integration(
            Object dependency,
            String dependencyVersion,
            SpawnerEventHandler eventHandler,
            Logger logger
    ) {
        if (!(dependency instanceof Plugin)
                || !dependency.getClass().getName().equals(EXPECTED_MAIN_CLASS)) {
            throw new IntegrationException("Detected MobStacker plugin has an incompatible main class");
        }

        this.plugin = (Plugin) dependency;
        this.dependencyVersion = Objects.requireNonNull(dependencyVersion, "dependencyVersion");
        this.api = MobStackerAPI.getInstance();
        if (api == null) {
            throw new IntegrationException("MobStacker has no initialized API");
        }

        this.listener = new AtlasStackerV1Listener(
                Objects.requireNonNull(eventHandler, "eventHandler"),
                Objects.requireNonNull(logger, "logger")
        );
        Bukkit.getPluginManager().registerEvents(listener, plugin);
    }

    @Override
    public String getId() {
        return "atlasstacker-v1";
    }

    @Override
    public int getSpawnerStackCount(Location location) {
        return api.getSpawnerStackAmount(location);
    }

    @Override
    public int getSpawnerStackCount(Block block) {
        return api.getSpawnerStackAmount(block);
    }

    @Override
    public String getIntegrationName() {
        return "AtlasStacker " + dependencyVersion;
    }

    @Override
    public void close() {
        HandlerList.unregisterAll(listener);
    }
}
