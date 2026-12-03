package com.massivecraft.factions.integration.combat.ctplus.v1;

import com.massivecraft.factions.integration.CombatIntegrationProvider;
import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.combat.CombatIntegration;

public final class CombatTagPlusV1Provider implements CombatIntegrationProvider {

    @Override
    public String getId() {
        return "combat-tag-plus-v1";
    }

    @Override
    public String getDependencyName() {
        return "CombatTagPlus";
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
    public CombatIntegration create(IntegrationContext context, IntegrationEnvironment environment) {
        return new CombatTagPlusV1Integration(context.getDependency());
    }
}
