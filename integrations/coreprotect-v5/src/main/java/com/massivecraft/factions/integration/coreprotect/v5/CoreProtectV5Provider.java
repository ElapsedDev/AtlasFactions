package com.massivecraft.factions.integration.coreprotect.v5;

import com.massivecraft.factions.integration.BlockHistoryIntegrationProvider;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryIntegration;

public final class CoreProtectV5Provider implements BlockHistoryIntegrationProvider {

    @Override
    public String getId() {
        return "coreprotect-api-v5";
    }

    @Override
    public String getDependencyName() {
        return "CoreProtect";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        return environment.isEnabled() && environment.getMajorVersion() >= 2;
    }

    @Override
    public BlockHistoryIntegration create(
            IntegrationContext context,
            IntegrationEnvironment environment
    ) {
        return new CoreProtectV5Integration(
                context.getDependency(),
                environment.getDependencyVersion()
        );
    }
}
