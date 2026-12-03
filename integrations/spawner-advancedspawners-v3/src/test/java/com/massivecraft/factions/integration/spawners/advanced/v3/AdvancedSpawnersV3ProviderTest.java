package com.massivecraft.factions.integration.spawners.advanced.v3;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdvancedSpawnersV3ProviderTest {

    private final AdvancedSpawnersV3Provider provider = new AdvancedSpawnersV3Provider();

    @Test
    void supportsEnabledAdvancedSpawnersOneThroughThree() {
        assertTrue(provider.supports(new IntegrationEnvironment("AdvancedSpawners", "1.2.6", true)));
        assertTrue(provider.supports(new IntegrationEnvironment("AdvancedSpawners", "3.6.13", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("AdvancedSpawners", "3.6.13", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("AdvancedSpawners", "4.0.0", true)));
    }

    @Test
    void rejectsAnUnexpectedMainClass() {
        IntegrationContext context = new IntegrationContext(
                "atlasfactions",
                Logger.getAnonymousLogger(),
                new Object()
        );

        assertThrows(
                IntegrationException.class,
                () -> provider.create(
                        context,
                        new IntegrationEnvironment("AdvancedSpawners", "3.6.13", true)
                )
        );
    }
}
