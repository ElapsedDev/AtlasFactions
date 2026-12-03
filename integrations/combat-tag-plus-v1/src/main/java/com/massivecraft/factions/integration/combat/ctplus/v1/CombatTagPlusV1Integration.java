package com.massivecraft.factions.integration.combat.ctplus.v1;

import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.combat.CombatIntegration;
import net.minelink.ctplus.CombatTagPlus;
import net.minelink.ctplus.TagManager;
import org.bukkit.entity.Player;

public final class CombatTagPlusV1Integration implements CombatIntegration {

    private final CombatTagPlus plugin;
    private final TagManager tagManager;

    public CombatTagPlusV1Integration(Object dependency) {
        if (!(dependency instanceof CombatTagPlus)) {
            throw new IntegrationException("Detected CombatTagPlus plugin has an incompatible main class");
        }

        this.plugin = (CombatTagPlus) dependency;
        this.tagManager = plugin.getTagManager();
        if (tagManager == null) {
            throw new IntegrationException("CombatTagPlus has no initialized tag manager");
        }
    }

    @Override
    public String getId() {
        return "combat-tag-plus-v1";
    }

    @Override
    public String getIntegrationName() {
        return "CombatTagPlus " + plugin.getDescription().getVersion();
    }

    @Override
    public boolean inCombat(Player player) {
        return player != null && tagManager.isTagged(player.getUniqueId());
    }
}
