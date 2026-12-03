package com.massivecraft.factions.integration.combat.ctplus.v1;

import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationException;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatTagPlusV1ProviderTest {

    private final CombatTagPlusV1Provider provider = new CombatTagPlusV1Provider();

    @Test
    void supportsEnabledCombatTagPlusOneOnly() {
        assertTrue(provider.supports(new IntegrationEnvironment("CombatTagPlus", "1.3.1", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("CombatTagPlus", "1.3.1", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("CombatTagPlus", "2.0.0", true)));
    }

    @Test
    void rejectsAPluginWithAnUnexpectedMainClass() {
        IntegrationEnvironment environment = new IntegrationEnvironment("CombatTagPlus", "1.3.1", true);
        IntegrationContext context = new IntegrationContext(
                "atlasfactions",
                Logger.getAnonymousLogger(),
                new Object()
        );

        assertThrows(IntegrationException.class, () -> provider.create(context, environment));
    }
}
