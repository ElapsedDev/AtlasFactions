package com.massivecraft.factions.integration.spawners.factionskore.v0;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactionsKoreV0ProviderTest {

    private final FactionsKoreV0Provider provider = new FactionsKoreV0Provider();

    @Test
    void supportsEnabledFactionsKoreZeroPointFourAndNewerMinorVersions() {
        assertTrue(provider.supports(new IntegrationEnvironment("FactionsKore", "0.4-BETA", true)));
        assertTrue(provider.supports(new IntegrationEnvironment("FactionsKore", "0.5.0", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("FactionsKore", "0.3.9", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("FactionsKore", "0.4-BETA", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("FactionsKore", "1.0.0", true)));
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
                        new IntegrationEnvironment("FactionsKore", "0.4-BETA", true)
                )
        );
    }
}
