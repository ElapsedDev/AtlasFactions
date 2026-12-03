package com.massivecraft.factions.integration.placeholders;

import org.bukkit.OfflinePlayer;

public final class UnavailablePlaceholderIntegration implements PlaceholderIntegration {

    @Override
    public String getId() {
        return "bukkit";
    }

    @Override
    public String replace(OfflinePlayer player, String text) {
        return text;
    }

    @Override
    public boolean isRegistered() {
        return false;
    }

    @Override
    public String getIntegrationName() {
        return "Bukkit";
    }
}
