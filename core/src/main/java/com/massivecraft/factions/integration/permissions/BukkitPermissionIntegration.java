package com.massivecraft.factions.integration.permissions;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.message.TL;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

final class BukkitPermissionIntegration implements PermissionIntegration {

    private final FactionsPlugin plugin;
    private final PermissionIntegration metadata;
    private final Logger logger;
    private final Map<String, String> descriptions;
    private final Set<String> reportedOperations;

    BukkitPermissionIntegration(FactionsPlugin plugin, PermissionIntegration metadata, Logger logger) {
        this.plugin = plugin;
        this.metadata = metadata;
        this.logger = logger;
        this.reportedOperations = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
        this.descriptions = loadDescriptions(plugin);
    }

    @Override
    public String getId() {
        return metadata instanceof UnavailablePermissionIntegration
                ? "bukkit-permissions"
                : "bukkit-permissions+" + metadata.getId();
    }

    @Override
    public String getName() {
        return metadata instanceof UnavailablePermissionIntegration
                ? "Bukkit permissions"
                : "Bukkit permissions with " + metadata.getName();
    }

    @Override
    public String getPrimaryGroup(OfflinePlayer player) {
        if (player == null) return " ";

        try {
            String group = metadata.getPrimaryGroup(player);
            return group == null || group.trim().isEmpty() ? " " : group;
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("primary group lookup", failure);
            return " ";
        }
    }

    @Override
    public String getPermissionDescription(String permission) {
        String description = permission == null ? null : descriptions.get(permission);
        return description == null || description.trim().isEmpty()
                ? TL.GENERIC_DOTHAT.toString()
                : description;
    }

    @Override
    public CompletableFuture<Boolean> checkOffline(UUID playerId, String... nodes) {
        return metadata.checkOffline(playerId, nodes);
    }

    @Override
    public boolean hasPermission(CommandSender player, String permission) {
        if (player == null || permission == null || permission.trim().isEmpty()) return false;

        try {
            return player.hasPermission(permission);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("Bukkit permission check", failure);
            return false;
        }
    }

    @Override
    public boolean hasPermission(CommandSender player, String permission, boolean informIfNot) {
        if (hasPermission(player, permission)) return true;
        if (!informIfNot || player == null) return false;

        try {
            player.sendMessage(plugin.getTextUtil().parse(
                    TL.GENERIC_NOPERMISSION.toString(),
                    permission,
                    getPermissionDescription(permission)
            ));
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("permission denial message", failure);
        }

        return false;
    }

    @Override
    public void close() {
        metadata.close();
    }

    private Map<String, String> loadDescriptions(FactionsPlugin plugin) {
        Map<String, String> loaded = new HashMap<>();

        try {
            for (org.bukkit.permissions.Permission permission : plugin.getDescription().getPermissions()) {
                loaded.put(permission.getName(), permission.getDescription());
            }
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("permission description loading", failure);
        }

        return Collections.unmodifiableMap(loaded);
    }

    private void reportFailure(String operation, Throwable failure) {
        if (!reportedOperations.add(operation)) return;

        logger.log(
                Level.SEVERE,
                "Permission integration failed during " + operation + "; its safe fallback was used.",
                failure
        );
    }
}
