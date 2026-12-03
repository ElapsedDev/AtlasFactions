package com.massivecraft.factions.integration.spawners.atlas.v1;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.SpawnerIntegrationProvider;
import com.massivecraft.factions.integration.spawners.SpawnerEventHandler;
import com.massivecraft.factions.integration.spawners.SpawnerIntegration;

public final class AtlasStackerV1Provider implements SpawnerIntegrationProvider {

    @Override
    public String getId() {
        return "atlasstacker-v1";
    }

    @Override
    public String getDependencyName() {
        return "MobStacker";
    }

    @Override
    public int getPriority() {
        return 300;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        return environment.isEnabled() && environment.getMajorVersion() == 1;
    }

    @Override
    public SpawnerIntegration create(IntegrationContext context, IntegrationEnvironment environment) {
        return new AtlasStackerV1Integration(
                context.getDependency(),
                environment.getDependencyVersion(),
                context.requireService(SpawnerEventHandler.class),
                context.getLogger()
        );
    }
}
