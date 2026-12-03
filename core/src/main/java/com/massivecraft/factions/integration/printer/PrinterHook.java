package com.massivecraft.factions.integration.printer;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.IntegrationSelector;
import com.massivecraft.factions.integration.IntegrationState;
import com.massivecraft.factions.integration.IntegrationStatus;
import com.massivecraft.factions.integration.PrinterIntegrationProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class PrinterHook {

    private static final String INTEGRATION_ID = "printer";
    private static final String DEPENDENCY_NAME = "PrinterMode";
    private static final PrinterIntegration UNAVAILABLE = new UnavailablePrinterIntegration();

    private static volatile PrinterIntegration instance = UNAVAILABLE;
    private static volatile IntegrationStatus status = new IntegrationStatus(
            INTEGRATION_ID,
            IntegrationState.NOT_INITIALIZED,
            "",
            "",
            "",
            "Printer integration has not been initialized"
    );
    private static volatile Logger logger;

    private PrinterHook() {}

    public static synchronized void integrate(FactionsPlugin plugin) {
        if (plugin == null) throw new IntegrationException("AtlasFactions plugin is required");

        reset();
        logger = plugin.getLogger();

        Plugin dependency = Bukkit.getPluginManager().getPlugin(DEPENDENCY_NAME);
        if (dependency == null) {
            unavailable(
                    IntegrationState.ABSENT,
                    "",
                    "PrinterMode is not installed; external printer restrictions are inactive",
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
                    "PrinterMode is installed but not enabled; external printer restrictions are inactive",
                    null
            );
            return;
        }
        if (environment.getMajorVersion() != 1 || environment.getMinorVersion() < 6) {
            unavailable(
                    IntegrationState.UNSUPPORTED,
                    environment.getDependencyVersion(),
                    "Only PrinterMode 1.6 or newer within the 1.x line is supported",
                    null
            );
            return;
        }

        try {
            PrinterPolicy policy = new BukkitPrinterPolicy();
            PrinterIntegration selected = IntegrationSelector.select(
                    environment,
                    new IntegrationContext("atlasfactions", logger, dependency)
                            .withService(PrinterPolicy.class, policy),
                    loadProviders(plugin.getClass().getClassLoader())
            );
            instance = selected;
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
                    failure.getMessage() + "; external printer restrictions are inactive",
                    failure
            );
        } catch (RuntimeException failure) {
            unavailable(
                    IntegrationState.FAILED,
                    environment.getDependencyVersion(),
                    "PrinterMode failed unexpectedly; external printer restrictions are inactive",
                    failure
            );
        }
    }

    public static PrinterIntegration getInstance() {
        return instance;
    }

    public static IntegrationStatus getStatus() {
        return status;
    }

    public static synchronized void reset() {
        PrinterIntegration current = instance;
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                IntegrationState.NOT_INITIALIZED,
                "",
                "",
                "",
                "Printer integration is stopped"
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
                activeLogger.log(Level.SEVERE, "Failed to close printer integration.", failure);
            }
        } finally {
            logger = null;
        }
    }

    private static List<PrinterIntegrationProvider> loadProviders(ClassLoader classLoader) {
        List<PrinterIntegrationProvider> providers = new ArrayList<>();

        try {
            ServiceLoader<PrinterIntegrationProvider> loaded = ServiceLoader.load(
                    PrinterIntegrationProvider.class,
                    classLoader
            );
            for (PrinterIntegrationProvider provider : loaded) {
                providers.add(provider);
            }
        } catch (ServiceConfigurationError failure) {
            throw new IntegrationException("Printer provider registry could not be loaded", failure);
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
