package com.massivecraft.factions.integration.permissions.vault;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.PermissionIntegrationProvider;
import com.massivecraft.factions.integration.permissions.PermissionIntegration;

public final class VaultPermissionProvider implements PermissionIntegrationProvider {

    @Override
    public String getId() {
        return "permissions-vault-v1";
    }

    @Override
    public String getDependencyName() {
        return "Vault";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        return environment.isEnabled() && environment.getMajorVersion() == 1;
    }

    @Override
    public PermissionIntegration create(IntegrationContext context, IntegrationEnvironment environment) {
        return new VaultPermissionIntegration();
    }
}
