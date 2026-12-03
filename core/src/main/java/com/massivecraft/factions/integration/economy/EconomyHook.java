package com.massivecraft.factions.integration.economy;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.integration.EconomyIntegrationProvider;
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

public class EconomyHook {

    private static final String INTEGRATION_ID = "economy";
    private static final String DEPENDENCY_NAME = "Vault";
    private static final EconomyIntegration UNAVAILABLE = new EconomyDisabled();

    private static volatile EconomyIntegration instance = UNAVAILABLE;
    private static volatile IntegrationStatus status = new IntegrationStatus(
            INTEGRATION_ID,
            IntegrationState.NOT_INITIALIZED,
            "",
            "",
            "",
            "Economy integration has not been initialized"
    );
    private static volatile Logger logger;

    public EconomyHook() {}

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
                    "Vault is not installed; economy features are disabled",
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
                    "Vault is installed but not enabled; economy features are disabled",
                    null
            );
            return;
        }

        if (environment.getMajorVersion() != 1) {
            unavailable(
                    IntegrationState.UNSUPPORTED,
                    environment.getDependencyVersion(),
                    "Only Vault major version 1 is supported; economy features are disabled",
                    null
            );
            return;
        }

        try {
            EconomyProvider selected = IntegrationSelector.select(
                    environment,
                    new IntegrationContext("atlasfactions", logger, dependency),
                    loadProviders(plugin.getClass().getClassLoader())
            );
            EconomyIntegration integration = new BukkitEconomyIntegration(selected, logger);
            instance = new SafeEconomyIntegration(integration, logger);
            status = new IntegrationStatus(
                    INTEGRATION_ID,
                    IntegrationState.ACTIVE,
                    environment.getDependencyName(),
                    environment.getDependencyVersion(),
                    selected.getId(),
                    selected.getName() + " initialized"
            );
            logger.info(status.toString());
        } catch (IntegrationException failure) {
            unavailable(
                    IntegrationState.FAILED,
                    environment.getDependencyVersion(),
                    failure.getMessage() + "; economy features are disabled",
                    failure
            );
        }
    }

    public static EconomyIntegration getInstance() {
        return instance;
    }

    public static IntegrationStatus getStatus() {
        return status;
    }

    public static synchronized void reset() {
        EconomyIntegration current = instance;
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                IntegrationState.NOT_INITIALIZED,
                "",
                "",
                "",
                "Economy integration is stopped"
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
                activeLogger.log(Level.SEVERE, "Failed to close economy integration " + current.getId() + ".", failure);
            }
        } finally {
            logger = null;
        }
    }

    private static List<EconomyIntegrationProvider> loadProviders(ClassLoader classLoader) {
        List<EconomyIntegrationProvider> providers = new ArrayList<>();

        try {
            ServiceLoader<EconomyIntegrationProvider> loaded = ServiceLoader.load(
                    EconomyIntegrationProvider.class,
                    classLoader
            );

            for (EconomyIntegrationProvider provider : loaded) {
                providers.add(provider);
            }
        } catch (ServiceConfigurationError failure) {
            throw new IntegrationException("Economy integration provider registry could not be loaded", failure);
        }

        return providers;
    }

    private static void unavailable(IntegrationState state, String version, String detail, Throwable failure) {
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
