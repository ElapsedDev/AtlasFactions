package com.massivecraft.factions.integration.combat;

import org.bukkit.entity.Player;

public class BukkitCombatHook implements CombatIntegration {

    @Override
    public boolean inCombat(Player player) {
        return false;
    }

    @Override
    public String getIntegrationName() {
        return "Bukkit";
    }
}
