package com.massivecraft.factions.integration.permissions;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.IntegrationSelector;
import com.massivecraft.factions.integration.IntegrationState;
import com.massivecraft.factions.integration.IntegrationStatus;
import com.massivecraft.factions.integration.PermissionIntegrationProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PermissionHook {

    private static final String INTEGRATION_ID = "permissions";
    private static final String LUCKPERMS = "LuckPerms";
    private static final String VAULT = "Vault";
    private static final PermissionIntegration UNAVAILABLE = new UnavailablePermissionIntegration();

    private static volatile PermissionIntegration instance = UNAVAILABLE;
    private static volatile IntegrationStatus status = new IntegrationStatus(
            INTEGRATION_ID,
            IntegrationState.NOT_INITIALIZED,
            "",
            "",
            "",
            "Permission integration has not been initialized"
    );
    private static volatile Logger logger;

    public PermissionHook() {}

    public static void integrate() {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        if (plugin == null) throw new IntegrationException("AtlasFactions is not active");

        integrate(plugin);
    }

    public static synchronized void integrate(FactionsPlugin plugin) {
        if (plugin == null) throw new IntegrationException("AtlasFactions plugin is required");

        reset();
        logger = plugin.getLogger();

        List<PermissionIntegrationProvider> providers;

        try {
            providers = loadProviders(plugin.getClass().getClassLoader());
        } catch (IntegrationException failure) {
            instance = new BukkitPermissionIntegration(plugin, UNAVAILABLE, logger);
            status = new IntegrationStatus(
                    INTEGRATION_ID,
                    IntegrationState.FAILED,
                    "",
                    "",
                    "bukkit-permissions",
                    failure.getMessage() + "; Bukkit permissions remain active"
            );
            logger.log(Level.WARNING, status.toString(), failure);
            return;
        }

        Resolution resolution = resolve(providers);

        instance = new BukkitPermissionIntegration(plugin, resolution.adapter, logger);
        status = resolution.status;

        if (status.isActive() || status.getState() == IntegrationState.ABSENT) {
            logger.info(status.toString());
        } else {
            logger.warning(status.toString());
        }
    }

    public static PermissionIntegration getInstance() {
        return instance;
    }

    /** Additional check for an already approved offline edit. Only an absent LuckPerms permits fallback. */
    public static CompletableFuture<Boolean> checkOfflineEdit(UUID playerId, String... nodes) {
        Plugin provider = Bukkit.getPluginManager().getPlugin(LUCKPERMS);
        if (provider == null) return CompletableFuture.completedFuture(true);
        if (!provider.isEnabled()) return CompletableFuture.completedFuture(false);
        return instance.checkOffline(playerId, nodes);
    }

    public static IntegrationStatus getStatus() {
        return status;
    }

    public static synchronized void reset() {
        PermissionIntegration current = instance;
        instance = UNAVAILABLE;
        status = new IntegrationStatus(
                INTEGRATION_ID,
                IntegrationState.NOT_INITIALIZED,
                "",
                "",
                "",
                "Permission integration is stopped"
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
                        "Failed to close permission integration " + current.getId() + ".",
                        failure
                );
            }
        } finally {
            logger = null;
        }
    }

    private static Resolution resolve(List<PermissionIntegrationProvider> providers) {
        IntegrationStatus degraded = null;

        for (String dependencyName : new String[]{LUCKPERMS, VAULT}) {
            Plugin dependency = Bukkit.getPluginManager().getPlugin(dependencyName);
            if (dependency == null) continue;

            String version = dependency.getDescription().getVersion();
            IntegrationEnvironment environment = new IntegrationEnvironment(
                    dependency.getName(),
                    version,
                    dependency.isEnabled()
            );

            if (!environment.isEnabled()) {
                degraded = prefer(degraded, unavailableStatus(
                        IntegrationState.DISABLED,
                        environment,
                        dependencyName + " is installed but not enabled"
                ));
                continue;
            }

            if (!supportsKnownMajor(dependencyName, environment.getMajorVersion())) {
                degraded = prefer(degraded, unavailableStatus(
                        IntegrationState.UNSUPPORTED,
                        environment,
                        supportedVersionMessage(dependencyName)
                ));
                continue;
            }

            try {
                PermissionIntegration selected = IntegrationSelector.select(
                        environment,
                        new IntegrationContext("atlasfactions", logger, dependency),
                        providers
                );

                return new Resolution(
                        selected,
                        new IntegrationStatus(
                                INTEGRATION_ID,
                                IntegrationState.ACTIVE,
                                environment.getDependencyName(),
                                environment.getDependencyVersion(),
                                selected.getId(),
                                selected.getName() + " initialized; Bukkit remains authoritative for permission nodes"
                        )
                );
            } catch (IntegrationException failure) {
                logger.log(
                        Level.WARNING,
                        "Could not initialize " + dependencyName
                                + " permission metadata; trying the next provider.",
                        failure
                );
                degraded = prefer(degraded, unavailableStatus(
                        IntegrationState.FAILED,
                        environment,
                        failure.getMessage()
                ));
            }
        }

        if (degraded == null) {
            degraded = new IntegrationStatus(
                    INTEGRATION_ID,
                    IntegrationState.ABSENT,
                    "",
                    "",
                    "bukkit-permissions",
                    "Bukkit permissions active; no external group provider is installed"
            );
        }

        return new Resolution(UNAVAILABLE, degraded);
    }

    private static IntegrationStatus unavailableStatus(
            IntegrationState state,
            IntegrationEnvironment environment,
            String detail
    ) {
        return new IntegrationStatus(
                INTEGRATION_ID,
                state,
                environment.getDependencyName(),
                environment.getDependencyVersion(),
                "bukkit-permissions",
                detail + "; Bukkit permissions remain active"
        );
    }

    private static IntegrationStatus prefer(IntegrationStatus current, IntegrationStatus candidate) {
        if (current == null) return candidate;
        return severity(candidate.getState()) > severity(current.getState()) ? candidate : current;
    }

    private static int severity(IntegrationState state) {
        switch (state) {
            case FAILED:
                return 3;
            case UNSUPPORTED:
                return 2;
            case DISABLED:
                return 1;
            default:
                return 0;
        }
    }

    private static boolean supportsKnownMajor(String dependencyName, int majorVersion) {
        if (LUCKPERMS.equals(dependencyName)) return majorVersion == 5;
        if (VAULT.equals(dependencyName)) return majorVersion == 1;
        return false;
    }

    private static String supportedVersionMessage(String dependencyName) {
        if (LUCKPERMS.equals(dependencyName)) return "Only LuckPerms major version 5 is supported directly";
        return "Only Vault major version 1 is supported";
    }

    private static List<PermissionIntegrationProvider> loadProviders(ClassLoader classLoader) {
        List<PermissionIntegrationProvider> providers = new ArrayList<>();

        try {
            ServiceLoader<PermissionIntegrationProvider> loaded = ServiceLoader.load(
                    PermissionIntegrationProvider.class,
                    classLoader
            );

            for (PermissionIntegrationProvider provider : loaded) {
                providers.add(provider);
            }
        } catch (ServiceConfigurationError failure) {
            throw new IntegrationException("Permission integration provider registry could not be loaded", failure);
        }

        return providers;
    }

    private static final class Resolution {

        private final PermissionIntegration adapter;
        private final IntegrationStatus status;

        private Resolution(PermissionIntegration adapter, IntegrationStatus status) {
            this.adapter = adapter;
            this.status = status;
        }
    }
}
