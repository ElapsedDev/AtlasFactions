package com.massivecraft.factions.integration.essentialsx.v2;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EssentialsXV2ProviderTest {

    private final EssentialsXV2Provider provider = new EssentialsXV2Provider();

    @Test
    void supportsEnabledEssentialsXFromTwoEighteen() {
        assertFalse(provider.supports(new IntegrationEnvironment("Essentials", "2.17.2", true)));
        assertTrue(provider.supports(new IntegrationEnvironment("Essentials", "2.18.0.0", true)));
        assertTrue(provider.supports(new IntegrationEnvironment("Essentials", "2.22.0", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("Essentials", "2.22.0", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("Essentials", "3.0.0", true)));
    }

    @Test
    void rejectsAPluginWithAnUnexpectedMainClass() {
        IntegrationEnvironment environment = new IntegrationEnvironment("Essentials", "2.18.0.0", true);
        IntegrationContext context = new IntegrationContext(
                "atlasfactions",
                Logger.getAnonymousLogger(),
                new Object()
        );

        assertThrows(IntegrationException.class, () -> provider.create(context, environment));
    }
}
