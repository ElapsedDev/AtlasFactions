package com.massivecraft.factions.integration.permissions;

import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

final class UnavailablePermissionIntegration implements PermissionIntegration {

    @Override
    public String getId() {
        return "permission-unavailable";
    }

    @Override
    public String getName() {
        return "No external permission integration";
    }

    @Override
    public String getPrimaryGroup(OfflinePlayer player) {
        return " ";
    }

    @Override
    public String getPermissionDescription(String permission) {
        return "";
    }

    @Override
    public boolean hasPermission(CommandSender player, String permission) {
        return false;
    }

    @Override
    public boolean hasPermission(CommandSender player, String permission, boolean informIfNot) {
        return false;
    }
}
