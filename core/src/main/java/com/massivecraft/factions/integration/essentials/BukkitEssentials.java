package com.massivecraft.factions.integration.essentials;

import org.bukkit.Location;
import org.bukkit.entity.Player;

public class BukkitEssentials implements EssentialsIntegration {

    @Override
    public String getId() {
        return "bukkit";
    }

    @Override
    public boolean canFly(Player player) {
        return false;
    }

    @Override
    public boolean handleTeleport(Player player, Location location) {
        return false;
    }

    @Override
    public boolean isVanished(Player player) {
        return false;
    }

    @Override
    public String getIntegrationName() {
        return "BukkitEssentials";
    }

}
