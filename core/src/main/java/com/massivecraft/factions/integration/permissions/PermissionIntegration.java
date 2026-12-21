package com.massivecraft.factions.integration.permissions;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface PermissionIntegration extends IntegrationAdapter {

    String getPrimaryGroup(OfflinePlayer player);

    default CompletableFuture<Boolean> checkOffline(UUID playerId, String... nodes) {
        return CompletableFuture.completedFuture(false);
    }

    String getPermissionDescription(String permission);

    boolean hasPermission(CommandSender player, String permission);

    boolean hasPermission(CommandSender player, String permission, boolean informIfNot);

    @Override
    default String getName() {
        return "Permission integration";
    }
}
