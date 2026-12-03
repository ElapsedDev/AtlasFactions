package com.massivecraft.factions.integration.combat;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.entity.Player;

public interface CombatIntegration extends IntegrationAdapter {

    boolean inCombat(Player player);

    String getIntegrationName();

    @Override
    default String getName() {
        return getIntegrationName();
    }
}
