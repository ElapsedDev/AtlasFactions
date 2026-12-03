package com.massivecraft.factions.integration.coreprotect.v5;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreProtectV5ProviderTest {

    private final CoreProtectV5Provider provider = new CoreProtectV5Provider();

    @Test
    void supportsEnabledCoreProtectFromPluginMajorTwo() {
        assertTrue(provider.supports(new IntegrationEnvironment("CoreProtect", "2.12.0", true)));
        assertTrue(provider.supports(new IntegrationEnvironment("CoreProtect", "24.0", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("CoreProtect", "1.9", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("CoreProtect", "24.0", false)));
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
                        new IntegrationEnvironment("CoreProtect", "2.12.0", true)
                )
        );
    }
}
