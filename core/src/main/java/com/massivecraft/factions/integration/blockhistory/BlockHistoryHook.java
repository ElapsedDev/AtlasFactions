package com.massivecraft.factions.integration.blockhistory;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.integration.BlockHistoryIntegrationProvider;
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

public final class BlockHistoryHook {

    private static final String INTEGRATION_ID = "block-history";
    private static final String DEPENDENCY_NAME = "CoreProtect";
    private static final BlockHistoryIntegration UNAVAILABLE = new UnavailableBlockHistoryIntegration();

    private static volatile BlockHistoryIntegration instance = UNAVAILABLE;
    private static volatile IntegrationStatus status = new IntegrationStatus(
            INTEGRATION_ID,
            IntegrationState.NOT_INITIALIZED,
            "",
            "",
            "",
            "Block-history integration has not been initialized"
    );
    private static volatile Logger logger;

    private BlockHistoryHook() {}

    public static synchronized void integrate(FactionsPlugin plugin) {
        if (plugin == null) throw new IntegrationException("AtlasFactions plugin is required");

        reset();
        logger = plugin.getLogger();

        Plugin dependency = Bukkit.getPluginManager().getPlugin(DEPENDENCY_NAME);
        if (dependency == null) {
            unavailable(
                    IntegrationState.ABSENT,
                    "",
                    "CoreProtect is not installed; faction inspect is unavailable",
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
                    "CoreProtect is installed but not enabled; faction inspect is unavailable",
                    null
            );
            return;
        }
        if (environment.getMajorVersion() < 2) {
            unavailable(
                    IntegrationState.UNSUPPORTED,
                    environment.getDependencyVersion(),
                    "CoreProtect requires plugin major version 2 or newer",
                    null
            );
            return;
        }

        try {
            BlockHistoryIntegration selected = IntegrationSelector.select(
                    environment,
                    new IntegrationContext("atlasfactions", logger, dependency),
                    loadProviders(plugin.getClass().getClassLoader())
            );
            instance = new SafeBlockHistoryIntegration(selected, logger);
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
            unavailable(
                    IntegrationState.FAILED,
                    environment.getDependencyVersion(),
                    failure.getMessage() + "; faction inspect is unavailable",
                    failure
            );
        } catch (RuntimeException failure) {
            unavailable(
                    IntegrationState.FAILED,
                    environment.getDependencyVersion(),
                    "CoreProtect failed unexpectedly; faction inspect is unavailable",
                    failure
            );
        }
    }

    public static BlockHistoryIntegration getInstance() {
        return instance;
    }

    public static IntegrationStatus getStatus() {
        return status;
    }

    public static synchronized void reset() {
        BlockHistoryIntegration current = instance;
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                IntegrationState.NOT_INITIALIZED,
                "",
                "",
                "",
                "Block-history integration is stopped"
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
                activeLogger.log(Level.SEVERE, "Failed to close block-history integration.", failure);
            }
        } finally {
            logger = null;
        }
    }

    private static List<BlockHistoryIntegrationProvider> loadProviders(ClassLoader classLoader) {
        List<BlockHistoryIntegrationProvider> providers = new ArrayList<>();

        try {
            ServiceLoader<BlockHistoryIntegrationProvider> loaded = ServiceLoader.load(
                    BlockHistoryIntegrationProvider.class,
                    classLoader
            );
            for (BlockHistoryIntegrationProvider provider : loaded) {
                providers.add(provider);
            }
        } catch (ServiceConfigurationError failure) {
            throw new IntegrationException("Block-history provider registry could not be loaded", failure);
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
