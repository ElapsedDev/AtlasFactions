package com.massivecraft.factions.integration.regions;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.IntegrationSelector;
import com.massivecraft.factions.integration.IntegrationState;
import com.massivecraft.factions.integration.IntegrationStatus;
import com.massivecraft.factions.integration.RegionIntegrationProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class RegionHook {

    private static final String INTEGRATION_ID = "regions";
    private static final String DEPENDENCY_NAME = "WorldGuard";
    private static final RegionIntegration UNAVAILABLE = new UnavailableRegionIntegration();

    private static volatile RegionIntegration instance = UNAVAILABLE;
    private static volatile IntegrationStatus status = new IntegrationStatus(
            INTEGRATION_ID,
            IntegrationState.NOT_INITIALIZED,
            "",
            "",
            "",
            "Region integration has not been initialized"
    );
    private static volatile Logger logger;

    private RegionHook() {}

    public static void integrate() {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        if (plugin == null) throw new IntegrationException("AtlasFactions is not active");

        integrate(plugin);
    }

    public static synchronized void integrate(FactionsPlugin plugin) {
        reset();
        logger = plugin.getLogger();

        boolean required = Conf.worldGuardChecking || Conf.worldGuardBuildPriority;
        Plugin dependency = Bukkit.getPluginManager().getPlugin(DEPENDENCY_NAME);

        if (dependency == null) {
            unavailable(
                    IntegrationState.ABSENT,
                    "",
                    "WorldGuard is not installed",
                    required,
                    null
            );
            return;
        }

        String version = dependency.getDescription().getVersion();
        IntegrationEnvironment environment = new IntegrationEnvironment(
                dependency.getName(),
                version,
                dependency.isEnabled()
        );

        if (!environment.isEnabled()) {
            unavailable(
                    IntegrationState.DISABLED,
                    environment.getDependencyVersion(),
                    "WorldGuard is installed but not enabled",
                    required,
                    null
            );
            return;
        }

        if (environment.getMajorVersion() != 6 && environment.getMajorVersion() != 7) {
            unavailable(
                    IntegrationState.UNSUPPORTED,
                    environment.getDependencyVersion(),
                    "Only WorldGuard major versions 6 and 7 are supported",
                    required,
                    null
            );
            return;
        }

        RegionIntegration selected;

        try {
            selected = IntegrationSelector.select(
                    environment,
                    new IntegrationContext("atlasfactions", logger, dependency),
                    loadProviders(plugin.getClass().getClassLoader())
            );
        } catch (IntegrationException exception) {
            unavailable(
                    IntegrationState.FAILED,
                    environment.getDependencyVersion(),
                    exception.getMessage(),
                    required,
                    exception
            );
            return;
        }

        instance = new SafeRegionIntegration(selected, logger);
        status = new IntegrationStatus(
                INTEGRATION_ID,
                IntegrationState.ACTIVE,
                environment.getDependencyName(),
                environment.getDependencyVersion(),
                selected.getId(),
                selected.getName() + " initialized"
        );
        logger.info(status.toString());
    }

    public static RegionIntegration getInstance() {
        return instance;
    }

    public static IntegrationStatus getStatus() {
        return status;
    }

    public static synchronized void reset() {
        RegionIntegration current = instance;
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                IntegrationState.NOT_INITIALIZED,
                "",
                "",
                "",
                "Region integration is stopped"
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
                activeLogger.log(Level.SEVERE, "Failed to close region integration " + current.getId() + ".", failure);
            }
        } finally {
            logger = null;
        }
    }

    private static List<RegionIntegrationProvider> loadProviders(ClassLoader classLoader) {
        List<RegionIntegrationProvider> providers = new ArrayList<>();

        try {
            ServiceLoader<RegionIntegrationProvider> loaded = ServiceLoader.load(
                    RegionIntegrationProvider.class,
                    classLoader
            );

            for (RegionIntegrationProvider provider : loaded) {
                providers.add(provider);
            }
        } catch (ServiceConfigurationError failure) {
            throw new IntegrationException("Region integration provider registry could not be loaded", failure);
        }

        return providers;
    }

    private static void unavailable(IntegrationState state, String version, String detail,
                                    boolean required, Throwable failure) {
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                state,
                DEPENDENCY_NAME,
                version,
                "",
                detail
        );

        if (required) {
            throw new IntegrationException(
                    detail + ". Disable worldGuardChecking and worldGuardBuildPriority or install a supported adapter.",
                    failure
            );
        }

        if (failure == null) {
            logger.info(status.toString());
        } else {
            logger.log(Level.WARNING, status.toString(), failure);
        }
    }
}
