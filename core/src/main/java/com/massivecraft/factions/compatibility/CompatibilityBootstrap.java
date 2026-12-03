package com.massivecraft.factions.compatibility;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.ServiceLoader;

public final class CompatibilityBootstrap {

    private CompatibilityBootstrap() {}

    public static CompatibilityAdapter initialize(JavaPlugin plugin) {
        ServerEnvironment environment = BukkitServerEnvironment.detect();
        ServiceLoader<CompatibilityProvider> providers = ServiceLoader.load(
                CompatibilityProvider.class,
                plugin.getClass().getClassLoader()
        );
        CompatibilityProvider provider = Compatibility.select(environment, providers);
        CompatibilityAdapter adapter = provider.create(plugin.getName().toLowerCase(), environment);

        if (adapter == null) {
            throw new IllegalStateException(
                    "Compatibility provider returned no implementation: " + provider.getId()
            );
        }

        Compatibility.install(adapter);
        report(plugin, adapter);
        return adapter;
    }

    private static void report(JavaPlugin plugin, CompatibilityAdapter adapter) {
        ServerEnvironment environment = adapter.getEnvironment();

        plugin.getLogger().info("Compatibility report:");
        plugin.getLogger().info("  Distribution: " + adapter.getDistribution());
        plugin.getLogger().info("  Adapter: " + adapter.getId());
        plugin.getLogger().info("  Server: " + environment.getServerName()
                + " " + (environment.getMinecraftVersion() == null
                ? "unknown"
                : environment.getMinecraftVersion()));
        plugin.getLogger().info("  Java: " + environment.getJavaVersion());
        plugin.getLogger().info("  NMS: " + environment.getNmsRevision());

        for (Map.Entry<String, String> capability : adapter.getCapabilities().entrySet()) {
            plugin.getLogger().info("  " + capability.getKey() + ": " + capability.getValue());
        }

        for (Map.Entry<String, String> limitation : adapter.getLimitations().entrySet()) {
            plugin.getLogger().warning(
                    "  " + limitation.getKey() + ": DISABLED - " + limitation.getValue()
            );
        }
    }
}
