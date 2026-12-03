package com.massivecraft.factions.integration.permissions.luckperms.v5;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.PermissionIntegrationProvider;
import com.massivecraft.factions.integration.permissions.PermissionIntegration;

public final class LuckPerms5PermissionProvider implements PermissionIntegrationProvider {

    @Override
    public String getId() {
        return "permissions-luckperms-v5";
    }

    @Override
    public String getDependencyName() {
        return "LuckPerms";
    }

    @Override
    public int getPriority() {
        return 200;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        return environment.isEnabled() && environment.getMajorVersion() == 5;
    }

    @Override
    public PermissionIntegration create(IntegrationContext context, IntegrationEnvironment environment) {
        return new LuckPerms5PermissionIntegration();
    }
}
