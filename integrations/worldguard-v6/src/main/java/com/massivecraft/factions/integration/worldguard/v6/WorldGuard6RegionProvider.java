package com.massivecraft.factions.integration.worldguard.v6;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.RegionIntegrationProvider;
import com.massivecraft.factions.integration.regions.RegionIntegration;

public final class WorldGuard6RegionProvider implements RegionIntegrationProvider {

    @Override
    public String getId() {
        return "worldguard-v6";
    }

    @Override
    public String getDependencyName() {
        return "WorldGuard";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        return environment.isEnabled() && environment.getMajorVersion() == 6;
    }

    @Override
    public RegionIntegration create(IntegrationContext context, IntegrationEnvironment environment) {
        return new WorldGuard6RegionIntegration(context.getDependency());
    }
}
