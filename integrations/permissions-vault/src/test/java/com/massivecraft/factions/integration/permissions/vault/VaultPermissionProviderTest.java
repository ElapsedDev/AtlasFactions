package com.massivecraft.factions.integration.permissions.vault;

import com.massivecraft.factions.integration.IntegrationEnvironment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultPermissionProviderTest {

    private final VaultPermissionProvider provider = new VaultPermissionProvider();

    @Test
    void supportsEnabledVaultOneOnly() {
        assertTrue(provider.supports(new IntegrationEnvironment("Vault", "1.7.3-b131", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("Vault", "1.7.3-b131", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("Vault", "2.0.0", true)));
    }
}
