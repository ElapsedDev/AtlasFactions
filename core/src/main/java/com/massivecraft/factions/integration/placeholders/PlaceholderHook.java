package com.massivecraft.factions.integration.placeholders;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.IntegrationSelector;
import com.massivecraft.factions.integration.IntegrationState;
import com.massivecraft.factions.integration.IntegrationStatus;
import com.massivecraft.factions.integration.PlaceholderIntegrationProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class PlaceholderHook {

    private static final String INTEGRATION_ID = "placeholders";
    private static final String DEPENDENCY_NAME = "PlaceholderAPI";
    private static final PlaceholderIntegration UNAVAILABLE = new UnavailablePlaceholderIntegration();

    private static volatile PlaceholderIntegration instance = UNAVAILABLE;
    private static volatile IntegrationStatus status = new IntegrationStatus(
            INTEGRATION_ID,
            IntegrationState.NOT_INITIALIZED,
            "",
            "",
            "",
            "Placeholder integration has not been initialized"
    );
    private static volatile Logger logger;

    private PlaceholderHook() {}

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
                    "PlaceholderAPI is not installed; external placeholder replacement is disabled",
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
                    "PlaceholderAPI is installed but not enabled; external placeholder replacement is disabled",
                    null
            );
            return;
        }

        if (environment.getMajorVersion() != 2) {
            unavailable(
                    IntegrationState.UNSUPPORTED,
                    environment.getDependencyVersion(),
                    "Only PlaceholderAPI major version 2 is supported",
                    null
            );
            return;
        }

        try {
            PlaceholderResolver resolver = new ClipPlaceholderAPIManager();
            IntegrationContext context = new IntegrationContext(
                    "atlasfactions",
                    logger,
                    dependency
            ).withService(PlaceholderResolver.class, resolver);
            PlaceholderIntegration selected = IntegrationSelector.select(
                    environment,
                    context,
                    loadProviders(plugin.getClass().getClassLoader())
            );
            instance = new SafePlaceholderIntegration(selected, logger);
            status = new IntegrationStatus(
                    INTEGRATION_ID,
                    IntegrationState.ACTIVE,
                    environment.getDependencyName(),
                    environment.getDependencyVersion(),
                    selected.getId(),
                    selected.getIntegrationName() + " initialized"
            );
            logger.info(status.toString());
        } catch (IntegrationException failure) {
            unavailable(
                    IntegrationState.FAILED,
                    environment.getDependencyVersion(),
                    failure.getMessage() + "; external placeholder replacement is disabled",
                    failure
            );
        }
    }

    public static PlaceholderIntegration getInstance() {
        return instance;
    }

    public static IntegrationStatus getStatus() {
        return status;
    }

    public static synchronized void reset() {
        PlaceholderIntegration current = instance;
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                IntegrationState.NOT_INITIALIZED,
                "",
                "",
                "",
                "Placeholder integration is stopped"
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
                        "Failed to close placeholder integration " + current.getId() + ".",
                        failure
                );
            }
        } finally {
            logger = null;
        }
    }

    private static List<PlaceholderIntegrationProvider> loadProviders(ClassLoader classLoader) {
        List<PlaceholderIntegrationProvider> providers = new ArrayList<>();

        try {
            ServiceLoader<PlaceholderIntegrationProvider> loaded = ServiceLoader.load(
                    PlaceholderIntegrationProvider.class,
                    classLoader
            );

            for (PlaceholderIntegrationProvider provider : loaded) {
                providers.add(provider);
            }
        } catch (ServiceConfigurationError failure) {
            throw new IntegrationException("Placeholder integration provider registry could not be loaded", failure);
        }

        return providers;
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
