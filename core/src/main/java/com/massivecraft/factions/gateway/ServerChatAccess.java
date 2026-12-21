package com.massivecraft.factions.gateway;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.integration.permissions.PermissionHook;
import com.massivecraft.factions.integration.permissions.PermissionIntegration;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/** Per-link read access. An offline send always gets its own lookup. */
final class ServerChatAccess {

    private static final long REFRESH_MILLIS = 2500;

    private PermissionIntegration provider;
    private CompletableFuture<Boolean> lookup;
    private long refreshAt;
    private long validUntil;

    static boolean enabled() {
        return AtlasConfig.getInstance().getPlugin().isGatewayServerChat()
                && !FactionsPlugin.getInstance().isLocked();
    }

    static boolean allowedInGame(FPlayer member) {
        if (!enabled() || member.isAlt()) return false;
        if (member.isOnline()) {
            Player player = member.getPlayer();
            return Permission.LINK.has(player) && Permission.CHAT.has(player) && Permission.WEBCHAT_SERVER.has(player)
                    && CommandRestrictions.forPlayer(player, member).allows("f", "chat p");
        }
        OfflinePlayer player = Bukkit.getOfflinePlayer(UUID.fromString(member.getId()));
        return !player.isBanned() && (!Bukkit.hasWhitelist() || player.isWhitelisted())
                && Bukkit.getPluginManager().isPluginEnabled("LuckPerms")
                && CommandRestrictions.forOfflineMember(member).allows("f", "chat p");
    }

    static CompletableFuture<Boolean> checkOffline(PermissionIntegration integration, FPlayer member) {
        return integration.checkOffline(UUID.fromString(member.getId()),
                Permission.LINK.node, Permission.CHAT.node, Permission.WEBCHAT_SERVER.node);
    }

    boolean canRead(FPlayer member, long now) {
        if (member.isOnline()) {
            reset();
            return allowedInGame(member);
        }
        if (provider != PermissionHook.getInstance()) reset();
        if (!enabled() || !Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            reset();
            return false;
        }

        // Poll completed futures on the game thread. Never extend access on a slow or failed lookup.
        try {
            if (lookup != null && lookup.isDone()) {
                validUntil = Boolean.TRUE.equals(lookup.getNow(false)) ? refreshAt + REFRESH_MILLIS : 0;
                lookup = null;
            }
            if (now >= refreshAt && (lookup == null || now >= refreshAt + REFRESH_MILLIS)) {
                if (lookup != null) lookup.cancel(false);
                provider = PermissionHook.getInstance();
                refreshAt = now + REFRESH_MILLIS;
                if (!allowedInGame(member)) {
                    lookup = null;
                    validUntil = 0;
                    return false;
                }
                lookup = checkOffline(provider, member);
            }
        } catch (RuntimeException | LinkageError failure) {
            validUntil = 0;
            lookup = null;
            FactionsPlugin.getInstance().getLogger().log(Level.WARNING, "Could not check server chat access", failure);
        }
        return now < validUntil;
    }

    void reset() {
        if (lookup != null) lookup.cancel(false);
        lookup = null;
        provider = null;
        refreshAt = 0;
        validUntil = 0;
    }
}
