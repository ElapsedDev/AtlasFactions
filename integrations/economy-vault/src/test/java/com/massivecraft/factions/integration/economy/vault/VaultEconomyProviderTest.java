package com.massivecraft.factions.integration.economy.vault;

import com.massivecraft.factions.integration.IntegrationEnvironment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultEconomyProviderTest {

    private final VaultEconomyProvider provider = new VaultEconomyProvider();

    @Test
    void supportsEnabledVaultOneOnly() {
        assertTrue(provider.supports(new IntegrationEnvironment("Vault", "1.7.3", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("Vault", "1.7.3", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("Vault", "2.0.0", true)));
    }
}
