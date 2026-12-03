package com.massivecraft.factions.integration.permissions.vault;

import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.permissions.PermissionIntegration;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Objects;

public final class VaultPermissionIntegration implements PermissionIntegration {

    private final Permission permission;

    public VaultPermissionIntegration() {
        RegisteredServiceProvider<Permission> registration = Bukkit.getServicesManager()
                .getRegistration(Permission.class);

        if (registration == null || registration.getProvider() == null) {
            throw new IntegrationException("Vault has no registered permission provider");
        }

        this.permission = registration.getProvider();
        if (!permission.isEnabled()) {
            throw new IntegrationException("Vault's registered permission provider is disabled");
        }
    }

    @Override
    public String getId() {
        return "permissions-vault-v1";
    }

    @Override
    public String getName() {
        return "Vault 1 (" + permission.getName() + ")";
    }

    @Override
    public String getPrimaryGroup(OfflinePlayer player) {
        Objects.requireNonNull(player, "player");
        if (!permission.hasGroupSupport()) return " ";

        Player onlinePlayer = player.getPlayer();
        String worldName = onlinePlayer == null ? null : onlinePlayer.getWorld().getName();
        String group = permission.getPrimaryGroup(worldName, player);
        return group == null || group.trim().isEmpty() ? " " : group;
    }

    @Override
    public String getPermissionDescription(String permission) {
        return "";
    }

    @Override
    public boolean hasPermission(CommandSender player, String permission) {
        return player != null && permission != null && player.hasPermission(permission);
    }

    @Override
    public boolean hasPermission(CommandSender player, String permission, boolean informIfNot) {
        return hasPermission(player, permission);
    }
}
