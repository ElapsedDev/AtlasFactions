package com.massivecraft.factions.integration.permissions.luckperms.v5;

import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.permissions.PermissionIntegration;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.cacheddata.CachedPermissionData;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import net.luckperms.api.util.Tristate;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class LuckPerms5PermissionIntegration implements PermissionIntegration {

    private final LuckPerms luckPerms;

    public LuckPerms5PermissionIntegration() {
        RegisteredServiceProvider<LuckPerms> registration = Bukkit.getServicesManager()
                .getRegistration(LuckPerms.class);

        if (registration == null || registration.getProvider() == null) {
            throw new IntegrationException("LuckPerms 5 has not registered its API service");
        }

        this.luckPerms = registration.getProvider();
    }

    LuckPerms5PermissionIntegration(LuckPerms luckPerms) {
        this.luckPerms = Objects.requireNonNull(luckPerms);
    }

    @Override
    public CompletableFuture<Boolean> checkOffline(UUID playerId, String... nodes) {
        QueryOptions options = luckPerms.getContextManager().getStaticQueryOptions();
        return luckPerms.getUserManager().loadUser(playerId).thenApply(user -> {
            if (user == null || !playerId.equals(user.getUniqueId()) || nodes.length == 0) return false;
            CachedPermissionData permissions = user.getCachedData().getPermissionData(options);
            for (String node : nodes) {
                if (permissions.checkPermission(node) != Tristate.TRUE) return false;
            }
            return true;
        });
    }

    @Override
    public String getId() {
        return "permissions-luckperms-v5";
    }

    @Override
    public String getName() {
        return "LuckPerms 5";
    }

    @Override
    public String getPrimaryGroup(OfflinePlayer player) {
        Objects.requireNonNull(player, "player");

        User user = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (user == null) return " ";

        String group = user.getPrimaryGroup();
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
