package com.massivecraft.factions.integration.permissions;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

public interface PermissionIntegration extends IntegrationAdapter {

    String getPrimaryGroup(OfflinePlayer player);

    String getPermissionDescription(String permission);

    boolean hasPermission(CommandSender player, String permission);

    boolean hasPermission(CommandSender player, String permission, boolean informIfNot);

    @Override
    default String getName() {
        return "Permission integration";
    }
}
