package com.massivecraft.factions.integration.spawners.advanced.v3;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.SpawnerIntegrationProvider;
import com.massivecraft.factions.integration.spawners.SpawnerIntegration;

public final class AdvancedSpawnersV3Provider implements SpawnerIntegrationProvider {

    @Override
    public String getId() {
        return "advancedspawners-v1-v3";
    }

    @Override
    public String getDependencyName() {
        return "AdvancedSpawners";
    }

    @Override
    public int getPriority() {
        return 200;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        int major = environment.getMajorVersion();
        return environment.isEnabled() && major >= 1 && major <= 3;
    }

    @Override
    public SpawnerIntegration create(IntegrationContext context, IntegrationEnvironment environment) {
        return new AdvancedSpawnersV3Integration(
                context.getDependency(),
                environment.getDependencyVersion()
        );
    }
}
