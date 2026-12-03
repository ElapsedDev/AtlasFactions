package com.massivecraft.factions.integration.placeholderapi.v2;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.PlaceholderIntegrationProvider;
import com.massivecraft.factions.integration.placeholders.PlaceholderIntegration;
import com.massivecraft.factions.integration.placeholders.PlaceholderResolver;

public final class PlaceholderApiV2Provider implements PlaceholderIntegrationProvider {

    @Override
    public String getId() {
        return "placeholderapi-v2";
    }

    @Override
    public String getDependencyName() {
        return "PlaceholderAPI";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        return environment.isEnabled() && environment.getMajorVersion() == 2;
    }

    @Override
    public PlaceholderIntegration create(
            IntegrationContext context,
            IntegrationEnvironment environment
    ) {
        return new PlaceholderApiV2Integration(
                context.getDependency(),
                context.requireService(PlaceholderResolver.class),
                environment.getDependencyVersion()
        );
    }
}
