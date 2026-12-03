package com.massivecraft.factions.integration.economy.vault;

import com.massivecraft.factions.integration.EconomyIntegrationProvider;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.economy.EconomyProvider;

public final class VaultEconomyProvider implements EconomyIntegrationProvider {

    @Override
    public String getId() {
        return "economy-vault-v1";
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
    public EconomyProvider create(IntegrationContext context, IntegrationEnvironment environment) {
        return new VaultEconomyIntegration();
    }
}
