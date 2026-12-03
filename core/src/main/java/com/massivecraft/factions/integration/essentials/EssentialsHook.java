package com.massivecraft.factions.integration.essentials;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.integration.EssentialsIntegrationProvider;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.IntegrationSelector;
import com.massivecraft.factions.integration.IntegrationState;
import com.massivecraft.factions.integration.IntegrationStatus;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class EssentialsHook {

    private static final String INTEGRATION_ID = "essentials";
    private static final String DEPENDENCY_NAME = "Essentials";
    private static final EssentialsIntegration UNAVAILABLE = new BukkitEssentials();

    private static volatile EssentialsIntegration instance = UNAVAILABLE;
    private static volatile IntegrationStatus status = new IntegrationStatus(
            INTEGRATION_ID,
            IntegrationState.NOT_INITIALIZED,
            "",
            "",
            "",
            "Essentials integration has not been initialized"
    );
    private static volatile Logger logger;

    public EssentialsHook() {}

    public static void integrate() {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        if (plugin == null) throw new IntegrationException("AtlasFactions is not active");

        integrate(plugin);
    }

    public static synchronized void integrate(FactionsPlugin plugin) {
        if (plugin == null) throw new IntegrationException("AtlasFactions plugin is required");

        reset();
        logger = plugin.getLogger();

        Plugin dependency = Bukkit.getPluginManager().getPlugin(DEPENDENCY_NAME);
        if (dependency == null) {
            unavailable(
                    IntegrationState.ABSENT,
                    "",
                    "EssentialsX is not installed; Bukkit teleport and visibility behavior remains active",
                    null
            );
            return;
        }

        IntegrationEnvironment environment = new IntegrationEnvironment(
                dependency.getName(),
                dependency.getDescription().getVersion(),
                dependency.isEnabled()
        );

        if (!environment.isEnabled()) {
            unavailable(
                    IntegrationState.DISABLED,
                    environment.getDependencyVersion(),
                    "EssentialsX is installed but not enabled; Bukkit behavior remains active",
                    null
            );
            return;
        }

        if (environment.getMajorVersion() != 2 || environment.getMinorVersion() < 18) {
            unavailable(
                    IntegrationState.UNSUPPORTED,
                    environment.getDependencyVersion(),
                    "EssentialsX 2.18 or newer is required; Bukkit behavior remains active",
                    null
            );
            return;
        }

        EssentialsIntegration selected = null;

        try {
            selected = IntegrationSelector.select(
                    environment,
                    new IntegrationContext("atlasfactions", logger, dependency),
                    loadProviders(plugin.getClass().getClassLoader())
            );
            EssentialsIntegration safe = new SafeEssentialsIntegration(selected, logger);
            instance = new BukkitEssentialsIntegration(plugin, safe);
            status = new IntegrationStatus(
                    INTEGRATION_ID,
                    IntegrationState.ACTIVE,
                    environment.getDependencyName(),
                    environment.getDependencyVersion(),
                    selected.getId(),
                    selected.getIntegrationName() + " initialized"
            );
            logger.info(status.toString());
        } catch (IntegrationException | LinkageError failure) {
            closeFailedSelection(selected);
            unavailable(
                    IntegrationState.FAILED,
                    environment.getDependencyVersion(),
                    failure.getMessage() + "; Bukkit behavior remains active",
                    failure
            );
        } catch (RuntimeException failure) {
            closeFailedSelection(selected);
            unavailable(
                    IntegrationState.FAILED,
                    environment.getDependencyVersion(),
                    "EssentialsX integration failed to initialize; Bukkit behavior remains active",
                    failure
            );
        }
    }

    public static EssentialsIntegration getInstance() {
        return instance;
    }

    public static IntegrationStatus getStatus() {
        return status;
    }

    public static synchronized void reset() {
        EssentialsIntegration current = instance;
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                IntegrationState.NOT_INITIALIZED,
                "",
                "",
                "",
                "Essentials integration is stopped"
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
                        "Failed to close Essentials integration " + current.getId() + ".",
                        failure
                );
            }
        } finally {
            logger = null;
        }
    }

    private static List<EssentialsIntegrationProvider> loadProviders(ClassLoader classLoader) {
        List<EssentialsIntegrationProvider> providers = new ArrayList<>();

        try {
            ServiceLoader<EssentialsIntegrationProvider> loaded = ServiceLoader.load(
                    EssentialsIntegrationProvider.class,
                    classLoader
            );

            for (EssentialsIntegrationProvider provider : loaded) {
                providers.add(provider);
            }
        } catch (ServiceConfigurationError failure) {
            throw new IntegrationException("Essentials integration provider registry could not be loaded", failure);
        }

        return providers;
    }

    private static void closeFailedSelection(EssentialsIntegration selected) {
        if (selected == null) return;

        try {
            selected.close();
        } catch (RuntimeException | LinkageError closeFailure) {
            if (logger != null) {
                logger.log(Level.SEVERE, "Failed to close rejected Essentials integration.", closeFailure);
            }
        }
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
                DEPENDENCY_NAME,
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
