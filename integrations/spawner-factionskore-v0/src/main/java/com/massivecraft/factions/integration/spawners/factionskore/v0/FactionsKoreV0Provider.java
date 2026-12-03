package com.massivecraft.factions.integration.spawners.factionskore.v0;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.SpawnerIntegrationProvider;
import com.massivecraft.factions.integration.spawners.SpawnerIntegration;

public final class FactionsKoreV0Provider implements SpawnerIntegrationProvider {

    @Override
    public String getId() {
        return "factionskore-v0";
    }

    @Override
    public String getDependencyName() {
        return "FactionsKore";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        return environment.isEnabled()
                && environment.getMajorVersion() == 0
                && environment.getMinorVersion() >= 4;
    }

    @Override
    public SpawnerIntegration create(IntegrationContext context, IntegrationEnvironment environment) {
        return new FactionsKoreV0Integration(
                context.getDependency(),
                environment.getDependencyVersion()
        );
    }
}
