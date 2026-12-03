package com.massivecraft.factions.persist.store.backend;


import java.io.File;
import java.util.ServiceLoader;
import java.util.logging.Logger;

public final class StorageProviders {

    private StorageProviders() {}

    public static StorageRuntime open(String configuredName, File dataDirectory, Logger logger,
                                      String factionChestTitle) {
        String requested = configuredName == null ? "json" : configuredName.trim();
        StorageProvider selected = null;

        ServiceLoader<StorageProvider> providers = ServiceLoader.load(
                StorageProvider.class,
                StorageProviders.class.getClassLoader()
        );

        for (StorageProvider provider : providers) {
            if (!provider.getName().equalsIgnoreCase(requested)) continue;

            if (selected != null) {
                throw new IllegalStateException(
                        "Multiple storage providers matched " + requested + "."
                );
            }

            selected = provider;
        }

        if (selected == null) {
            throw new IllegalStateException(
                    "Storage backend " + requested + " is not installed."
            );
        }

        StorageRuntime runtime = selected.open(dataDirectory, logger, factionChestTitle);
        if (runtime == null) {
            throw new IllegalStateException(
                    "Storage provider " + selected.getName() + " returned no runtime."
            );
        }
        if (runtime.getBackend() == null) {
            runtime.close();
            throw new IllegalStateException(
                    "Storage provider " + selected.getName() + " returned no backend."
            );
        }

        return runtime;
    }
}
