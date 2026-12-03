package com.massivecraft.factions.integration.essentialsx.v2;

import com.massivecraft.factions.integration.EssentialsIntegrationProvider;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.essentials.EssentialsIntegration;

public final class EssentialsXV2Provider implements EssentialsIntegrationProvider {

    @Override
    public String getId() {
        return "essentialsx-v2";
    }

    @Override
    public String getDependencyName() {
        return "Essentials";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        return environment.isEnabled()
                && environment.getMajorVersion() == 2
                && environment.getMinorVersion() >= 18;
    }

    @Override
    public EssentialsIntegration create(
            IntegrationContext context,
            IntegrationEnvironment environment
    ) {
        return new EssentialsXV2Integration(
                context.getDependency(),
                environment.getDependencyVersion(),
                context.getLogger()
        );
    }
}
