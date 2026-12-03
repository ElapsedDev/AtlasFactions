package com.massivecraft.factions.integration.permissions.luckperms.v5;

import com.massivecraft.factions.integration.IntegrationEnvironment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LuckPerms5PermissionProviderTest {

    private final LuckPerms5PermissionProvider provider = new LuckPerms5PermissionProvider();

    @Test
    void supportsEnabledLuckPermsFiveOnly() {
        assertTrue(provider.supports(new IntegrationEnvironment("LuckPerms", "5.4.153", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("LuckPerms", "5.4.153", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("LuckPerms", "4.4.1", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("LuckPerms", "6.0.0", true)));
    }
}
