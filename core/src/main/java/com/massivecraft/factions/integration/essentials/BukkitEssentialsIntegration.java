package com.massivecraft.factions.integration.essentials;

import com.massivecraft.factions.*;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.databases.MiscData;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Collection;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class BukkitEssentialsIntegration implements EssentialsIntegration, Listener, Runnable {

    private static final long BACK_WINDOW_MILLIS = 30_000L;

    private final EssentialsIntegration delegate;
    private final ConcurrentMap<UUID, Long> backTeleports = new ConcurrentHashMap<>();
    private final TaskScheduler.TaskHandle homeProtectionTask;

    BukkitEssentialsIntegration(FactionsPlugin plugin, EssentialsIntegration delegate) {
        if (plugin == null) throw new NullPointerException("plugin");
        if (delegate == null) throw new NullPointerException("delegate");

        this.delegate = delegate;
        Bukkit.getPluginManager().registerEvents(this, plugin);

        try {
            this.homeProtectionTask = plugin.getTaskScheduler().runGlobalRepeating(
                    "essentials-home-protection",
                    20L,
                    20L * 30L,
                    this
            );
        } catch (RuntimeException | Error failure) {
            HandlerList.unregisterAll(this);
            throw failure;
        }
    }

    @EventHandler
    public void onBackCommandUse(PlayerCommandPreprocessEvent event) {
        if (!isBackCommand(event.getMessage())) return;

        backTeleports.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler
    public void onBackTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.COMMAND) return;

        Player player = event.getPlayer();
        Long requestedAt = backTeleports.remove(player.getUniqueId());
        if (requestedAt == null) return;
        if (System.currentTimeMillis() - requestedAt > BACK_WINDOW_MILLIS) return;

        Location destination = event.getTo();
        if (destination == null || destination.getWorld() == null) return;

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = Board.getInstance().getFactionAt(new FLocation(destination));
        if (fPlayer == null || faction == null) return;
        if (faction.getId().equals(fPlayer.getFactionId())) return;

        event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        backTeleports.remove(event.getPlayer().getUniqueId());
    }

    static boolean isBackCommand(String message) {
        if (message == null) return false;

        String normalized = message.trim().toLowerCase(Locale.ROOT);
        int separator = -1;
        for (int index = 0; index < normalized.length(); index++) {
            if (!Character.isWhitespace(normalized.charAt(index))) continue;

            separator = index;
            break;
        }
        String command = separator < 0 ? normalized : normalized.substring(0, separator);
        return command.equals("/back");
    }

    @Override
    public String getId() {
        return delegate.getId();
    }

    @Override
    public boolean canFly(Player player) {
        return delegate.canFly(player);
    }

    @Override
    public boolean handleTeleport(Player player, Location location) {
        if (!Conf.homesTeleportCommandEssentialsIntegration) return false;

        return delegate.handleTeleport(player, location);
    }

    @Override
    public boolean isVanished(Player player) {
        return delegate.isVanished(player);
    }

    @Override
    public Collection<EssentialsHome> getOnlineHomes() {
        return delegate.getOnlineHomes();
    }

    @Override
    public boolean deleteHome(UUID ownerId, String homeName) {
        return delegate.deleteHome(ownerId, homeName);
    }

    @Override
    public String getIntegrationName() {
        return delegate.getIntegrationName();
    }

    @Override
    public void run() {
        if (!AtlasConfig.getInstance().getFaction().isAntiEnemySetHome()) return;

        long now = System.currentTimeMillis();

        for (EssentialsHome externalHome : delegate.getOnlineHomes()) {
            Location location = externalHome.getLocation();
            if (location == null || location.getWorld() == null) continue;

            FactionsPlugin.getInstance().getTaskScheduler().runAtLocation(
                    "essentials-home-protection-" + externalHome.getOwnerId(),
                    location,
                    () -> inspectHome(externalHome, now)
            );
        }
    }

    private void inspectHome(EssentialsHome externalHome, long now) {
        UUID ownerId = externalHome.getOwnerId();
        String homeName = externalHome.getName();
        Location location = externalHome.getLocation();

        FPlayer fPlayer = FPlayers.getInstance().getByOfflinePlayer(Bukkit.getOfflinePlayer(ownerId));
        Faction faction = Board.getInstance().getFactionAt(new FLocation(location));
        if (fPlayer == null || faction == null) return;

        if (faction.getId().equals(fPlayer.getFactionId()) || faction.isSystemFaction()) {
            MiscData.removeHome(ownerId, homeName);
            return;
        }

        Long detectedAt = MiscData.getHomeDetectedAt(ownerId, homeName);
        if (detectedAt == null) {
            MiscData.markHome(ownerId, homeName, now);
            return;
        }

        if (now - detectedAt < AtlasConfig.getInstance().getFaction().getTemporaryHomeExpiration()) return;
        if (delegate.deleteHome(ownerId, homeName)) MiscData.removeHome(ownerId, homeName);
    }

    @Override
    public void close() {
        try {
            homeProtectionTask.cancel();
        } finally {
            try {
                HandlerList.unregisterAll(this);
                backTeleports.clear();
            } finally {
                delegate.close();
            }
        }
    }
}
