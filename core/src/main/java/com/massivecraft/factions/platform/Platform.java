package com.massivecraft.factions.platform;

import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.Set;

public final class Platform {

    private static volatile PlatformRuntime runtime;

    private Platform() {}

    public static PlatformRuntime initialize(JavaPlugin plugin) {
        Objects.requireNonNull(plugin, "plugin");

        if (runtime != null) {
            throw new IllegalStateException("Platform runtime is already initialized");
        }

        ServerEnvironment environment = Compatibility.get().getEnvironment();
        ServiceLoader<PlatformProvider> discovered = ServiceLoader.load(
                PlatformProvider.class,
                plugin.getClass().getClassLoader()
        );
        List<PlatformProvider> providers = select(environment, discovered);
        PlatformRuntime.Builder builder = new PlatformRuntime.Builder();

        try {
            for (PlatformProvider provider : providers) {
                provider.configure(plugin, environment, builder);

                if (!builder.hasContribution(provider.getId())) {
                    throw new IllegalStateException(
                            "Platform provider contributed no capabilities: " + provider.getId()
                    );
                }
            }

            PlatformRuntime selected = builder.build();
            runtime = selected;
            report(plugin, selected);
            return selected;
        } catch (RuntimeException | Error failure) {
            builder.close();
            throw failure;
        }
    }

    public static List<PlatformProvider> select(ServerEnvironment environment,
                                                Iterable<PlatformProvider> providers) {
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(providers, "providers");

        List<PlatformProvider> selected = new ArrayList<>();
        Set<String> ids = new HashSet<>();

        for (PlatformProvider provider : providers) {
            if (provider == null || !provider.supports(environment)) continue;

            String id = provider.getId();
            if (id == null || id.trim().isEmpty()) {
                throw new IllegalStateException("A matching platform provider has no id");
            }
            if (!ids.add(id)) {
                throw new IllegalStateException("Duplicate platform provider id: " + id);
            }

            selected.add(provider);
        }

        selected.sort(
                Comparator.comparingInt(PlatformProvider::getPriority)
                        .thenComparing(PlatformProvider::getId)
        );
        return selected;
    }

    public static boolean isInstalled() {
        return runtime != null;
    }

    public static PlatformRuntime get() {
        PlatformRuntime current = runtime;
        if (current == null) {
            throw new IllegalStateException("Server platform is unavailable outside an active plugin.");
        }
        return current;
    }

    public static void reset() {
        runtime = null;
    }

    private static void report(JavaPlugin plugin, PlatformRuntime runtime) {
        plugin.getLogger().info("Platform report:");

        for (Map.Entry<String, String> capability : runtime.getCapabilities().entrySet()) {
            plugin.getLogger().info("  " + capability.getKey() + ": " + capability.getValue());
        }

        for (Map.Entry<String, String> limitation : runtime.getLimitations().entrySet()) {
            plugin.getLogger().warning(
                    "  " + limitation.getKey() + ": DISABLED - " + limitation.getValue()
            );
        }
    }
}
