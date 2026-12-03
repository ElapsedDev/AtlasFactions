package com.massivecraft.factions.integration.spawners;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.IntegrationState;
import com.massivecraft.factions.integration.IntegrationStatus;
import com.massivecraft.factions.integration.IntegrationSelector;
import com.massivecraft.factions.integration.SpawnerIntegrationProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class SpawnerHook {

    private static final String INTEGRATION_ID = "spawners";
    private static final List<String> DEPENDENCY_PRIORITY = Arrays.asList(
            "MobStacker",
            "AdvancedSpawners",
            "FactionsKore"
    );
    private static final SpawnerIntegration UNAVAILABLE = new BukkitSpawnerHook();

    private static volatile SpawnerIntegration instance = UNAVAILABLE;
    private static volatile IntegrationStatus status = new IntegrationStatus(
            INTEGRATION_ID,
            IntegrationState.NOT_INITIALIZED,
            "",
            "",
            "",
            "Spawner integration has not been initialized"
    );
    private static volatile Logger logger;

    public SpawnerHook() {}

    public static void integrate() {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        if (plugin == null) throw new IntegrationException("AtlasFactions is not active");

        integrate(plugin);
    }

    public static synchronized void integrate(FactionsPlugin plugin) {
        if (plugin == null) throw new IntegrationException("AtlasFactions plugin is required");

        reset();
        logger = plugin.getLogger();

        List<SpawnerIntegrationProvider> providers;
        try {
            providers = loadProviders(plugin.getClass().getClassLoader());
        } catch (IntegrationException failure) {
            unavailable(
                    IntegrationState.FAILED,
                    "",
                    "Spawner provider registry could not be loaded; native Bukkit counts remain active",
                    failure
            );
            return;
        }

        IntegrationState fallbackState = IntegrationState.ABSENT;
        List<String> details = new ArrayList<>();

        for (String dependencyName : DEPENDENCY_PRIORITY) {
            Plugin dependency = Bukkit.getPluginManager().getPlugin(dependencyName);
            if (dependency == null) continue;

            IntegrationEnvironment environment = new IntegrationEnvironment(
                    dependency.getName(),
                    dependency.getDescription().getVersion(),
                    dependency.isEnabled()
            );

            if (!environment.isEnabled()) {
                fallbackState = stronger(fallbackState, IntegrationState.DISABLED);
                details.add(dependencyName + " is disabled");
                continue;
            }

            try {
                if (!hasSupportingProvider(environment, providers)) {
                    fallbackState = stronger(fallbackState, IntegrationState.UNSUPPORTED);
                    details.add(dependencyName + " " + environment.getDependencyVersion() + " is unsupported");
                    continue;
                }

                SpawnerIntegration selected = IntegrationSelector.select(
                        environment,
                        new IntegrationContext("atlasfactions", logger, dependency)
                                .withService(SpawnerEventHandler.class, new BukkitSpawnerEventHandler()),
                        providers
                );
                instance = new SafeSpawnerIntegration(selected, logger);
                status = new IntegrationStatus(
                        INTEGRATION_ID,
                        IntegrationState.ACTIVE,
                        environment.getDependencyName(),
                        environment.getDependencyVersion(),
                        selected.getId(),
                        selected.getIntegrationName() + " initialized"
                );
                logger.info(status.toString());
                return;
            } catch (IntegrationException | LinkageError failure) {
                fallbackState = IntegrationState.FAILED;
                details.add(dependencyName + " failed initialization");
                logger.log(
                        Level.WARNING,
                        "Spawner adapter for " + dependencyName
                                + " could not initialize; AtlasFactions will try the next supported provider.",
                        failure
                );
            } catch (RuntimeException failure) {
                fallbackState = IntegrationState.FAILED;
                details.add(dependencyName + " failed initialization");
                logger.log(
                        Level.WARNING,
                        "Spawner adapter for " + dependencyName
                                + " failed unexpectedly; AtlasFactions will try the next supported provider.",
                        failure
                );
            }
        }

        String detail = details.isEmpty()
                ? "No supported spawner plugin is installed; native Bukkit counts remain active"
                : String.join("; ", details) + "; native Bukkit counts remain active";
        unavailable(fallbackState, "", detail, null);
    }

    public static SpawnerIntegration getInstance() {
        return instance;
    }

    public static IntegrationStatus getStatus() {
        return status;
    }

    public static synchronized void reset() {
        SpawnerIntegration current = instance;
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                IntegrationState.NOT_INITIALIZED,
                "",
                "",
                "",
                "Spawner integration is stopped"
        );

        if (current == UNAVAILABLE) {
            logger = null;
            return;
        }

        try {
            current.close();
        } catch (RuntimeException | LinkageError failure) {
            Logger activeLogger = logger;
            if (activeLogger != null) {
                activeLogger.log(
                        Level.SEVERE,
                        "Failed to close spawner integration " + current.getId() + ".",
                        failure
                );
            }
        } finally {
            logger = null;
        }
    }

    private static List<SpawnerIntegrationProvider> loadProviders(ClassLoader classLoader) {
        List<SpawnerIntegrationProvider> providers = new ArrayList<>();

        try {
            ServiceLoader<SpawnerIntegrationProvider> loaded = ServiceLoader.load(
                    SpawnerIntegrationProvider.class,
                    classLoader
            );

            for (SpawnerIntegrationProvider provider : loaded) {
                providers.add(provider);
            }
        } catch (ServiceConfigurationError failure) {
            throw new IntegrationException("Spawner integration provider registry could not be loaded", failure);
        }

        return providers;
    }

    private static boolean hasSupportingProvider(
            IntegrationEnvironment environment,
            List<SpawnerIntegrationProvider> providers
    ) {
        for (SpawnerIntegrationProvider provider : providers) {
            if (provider == null
                    || !provider.getDependencyName().equalsIgnoreCase(environment.getDependencyName())) continue;

            if (provider.supports(environment)) return true;
        }

        return false;
    }

    private static IntegrationState stronger(IntegrationState current, IntegrationState candidate) {
        if (current == IntegrationState.FAILED || candidate == IntegrationState.FAILED) {
            return IntegrationState.FAILED;
        }
        if (current == IntegrationState.UNSUPPORTED || candidate == IntegrationState.UNSUPPORTED) {
            return IntegrationState.UNSUPPORTED;
        }
        if (current == IntegrationState.DISABLED || candidate == IntegrationState.DISABLED) {
            return IntegrationState.DISABLED;
        }
        return IntegrationState.ABSENT;
    }

    private static void unavailable(
            IntegrationState state,
            String version,
            String detail,
            Throwable failure
    ) {
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                state,
                String.join("/", DEPENDENCY_PRIORITY),
                version,
                "",
                detail
        );

        if (failure == null) {
            logger.info(status.toString());
        } else {
            logger.log(Level.WARNING, status.toString(), failure);
        }
    }
}
