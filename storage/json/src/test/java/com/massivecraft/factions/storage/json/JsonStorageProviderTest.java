package com.massivecraft.factions.storage.json;

import com.massivecraft.factions.persist.store.backend.StorageProviders;
import com.massivecraft.factions.persist.store.backend.StorageRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class JsonStorageProviderTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void providerLoadsWhenThreadContextCannotSeePluginServices() {
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();

        try {
            thread.setContextClassLoader(new ClassLoader(null) {});

            try (StorageRuntime runtime = StorageProviders.open(
                    "json",
                    temporaryDirectory.toFile(),
                    Logger.getAnonymousLogger(),
                    "Faction Chest"
            )) {
                assertNotNull(runtime.getBackend());
            }
        } finally {
            thread.setContextClassLoader(original);
        }
    }
}
