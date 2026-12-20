package com.massivecraft.factions.integration.essentials;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.databases.MiscData;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

final class BukkitEssentialsIntegration implements EssentialsIntegration, Listener, Runnable {

    private final EssentialsIntegration delegate;
    private final TaskScheduler.TaskHandle homeProtectionTask;
    private final Listener backListener;
    private final Map<UUID, BackRequest> backRequests = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Location>> verifiedHomes = new ConcurrentHashMap<>();
    private volatile long scanNumber;

    BukkitEssentialsIntegration(FactionsPlugin plugin, EssentialsIntegration delegate) {
        if (plugin == null) throw new NullPointerException("plugin");
        if (delegate == null) throw new NullPointerException("delegate");

        this.delegate = delegate;
        this.backListener = delegate.createBackListener((player, target) -> takeBackRequest(player, target, true),
                this::backBlocked);
        try {
            Bukkit.getPluginManager().registerEvents(this, plugin);
            if (backListener != null) Bukkit.getPluginManager().registerEvents(backListener, plugin);
            this.homeProtectionTask = plugin.getTaskScheduler().runGlobalRepeating(
                    "essentials-home-protection",
                    20L,
                    20L * 30L,
                    this
            );
        } catch (RuntimeException | Error failure) {
            unregisterListeners();
            throw failure;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBackCommandUse(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        backRequests.remove(player.getUniqueId());
        String message = event.getMessage().trim();
        String label = commandLabel(message);
        if (label.isEmpty()) return;
        PluginCommand command = Bukkit.getPluginCommand(label);
        if (command == null || !"back".equalsIgnoreCase(command.getName())
                || !EssentialsHook.DEPENDENCY_NAME.equals(command.getPlugin().getName())) return;

        String arguments = message.substring(label.length() + 1).trim();
        Location destination = getBackLocation(player, !arguments.isEmpty());
        boolean personal = destination != null;
        if (!personal && !arguments.isEmpty()) {
            // EssentialsX allows /back <own name> with back.others. For partial names
            // let its warmup identify the actual player before applying claim policy.
            String target = arguments.split("\\s+", 2)[0];
            personal = player.getName().equalsIgnoreCase(target);
            destination = getBackLocation(player, false);
        }
        if (destination == null || destination.getWorld() == null) return;

        if (personal && backBlocked(player, destination)) {
            event.setCancelled(true);
            return;
        }

        // The provider takes the request during command dispatch. Failed commands expire next tick.
        UUID id = player.getUniqueId();
        BackRequest expected = new BackRequest(destination.clone(), personal);
        backRequests.put(id, expected);
        FactionsPlugin.getInstance().getTaskScheduler().runGlobalDelayed("essentials-back-request", 1L,
                () -> backRequests.remove(id, expected));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onImmediateBack(PlayerTeleportEvent event) {
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.COMMAND
                && takeBackRequest(event.getPlayer(), event.getTo(), false)
                && backBlocked(event.getPlayer(), event.getTo())) {
            event.setCancelled(true);
        }
    }

    private boolean takeBackRequest(Player player, Location target, boolean providerWarmup) {
        UUID id = player.getUniqueId();
        BackRequest request = backRequests.get(id);
        return request != null && (request.personal || providerWarmup)
                && request.destination.equals(target) && backRequests.remove(id, request);
    }

    private static final class BackRequest {
        final Location destination;
        final boolean personal;

        BackRequest(Location destination, boolean personal) {
            this.destination = destination;
            this.personal = personal;
        }
    }

    private boolean backBlocked(Player player, Location destination) {
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = Board.getInstance().getFactionAt(new FLocation(destination));
        return fPlayer != null && faction != null && !faction.getId().equals(fPlayer.getFactionId());
    }

    private void unregisterListeners() {
        HandlerList.unregisterAll(this);
        if (backListener != null) HandlerList.unregisterAll(backListener);
        backRequests.clear();
    }

    static String commandLabel(String message) {
        if (message == null || !message.startsWith("/")) return "";

        int end = 1;
        while (end < message.length() && !Character.isWhitespace(message.charAt(end))) end++;
        return message.substring(1, end).toLowerCase(Locale.ROOT);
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
    public Location getBackLocation(Player player, boolean hasArguments) {
        return delegate.getBackLocation(player, hasArguments);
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
    public boolean deleteHomeIfUnchanged(EssentialsHome expected) {
        return delegate.deleteHomeIfUnchanged(expected);
    }

    @Override
    public String getIntegrationName() {
        return delegate.getIntegrationName();
    }

    @Override
    public void run() {
        long scan = ++scanNumber;
        if (!AtlasConfig.getInstance().getFaction().isAntiEnemySetHome()) {
            verifiedHomes.clear();
            return;
        }

        // Only online owners can have a confirmed missing home. Keep offline deadlines until they return.
        Map<UUID, Map<String, Location>> previous = new HashMap<>();
        for (Player owner : Bukkit.getOnlinePlayers()) {
            if (!owner.isOnline()) continue;
            UUID id = owner.getUniqueId();
            Map<String, Location> homes = verifiedHomes.remove(id);
            if (homes != null) previous.put(id, homes);
        }

        for (EssentialsHome home : delegate.getOnlineHomes()) {
            Location location = home.getLocation();
            if (location.getWorld() == null) continue;
            Location prior = previous.getOrDefault(home.getOwnerId(), Collections.emptyMap()).get(home.getName());
            FactionsPlugin.getInstance().getTaskScheduler().runAtLocation(
                    "essentials-home-protection-" + home.getOwnerId(),
                    location,
                    () -> inspectHome(home, prior, scan)
            );
        }
    }

    private void inspectHome(EssentialsHome externalHome, Location prior, long scan) {
        if (scan != scanNumber || !AtlasConfig.getInstance().getFaction().isAntiEnemySetHome()) return;

        UUID ownerId = externalHome.getOwnerId();
        String homeName = externalHome.getName();
        Location location = externalHome.getLocation();

        Player owner = Bukkit.getPlayer(ownerId);
        if (owner == null || !owner.isOnline()) {
            if (location.equals(prior)) rememberHome(ownerId, homeName, prior);
            return;
        }
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(owner);
        Faction faction = Board.getInstance().getFactionAt(new FLocation(location));
        if (fPlayer == null || faction == null) return;

        if (faction.getId().equals(fPlayer.getFactionId()) || faction.isSystemFaction()) {
            MiscData.removeHome(ownerId, homeName);
            return;
        }

        long now = GameTime.millis();
        Long detectedAt = MiscData.getHomeDetectedAt(ownerId, homeName);
        if (detectedAt == null || !location.equals(prior)) {
            MiscData.markHome(ownerId, homeName, now);
        } else if (now - detectedAt >= AtlasConfig.getInstance().getFaction().getTemporaryHomeExpiration()
                && delegate.deleteHomeIfUnchanged(externalHome)) {
            MiscData.removeHome(ownerId, homeName);
            return;
        }
        rememberHome(ownerId, homeName, location);
    }

    private void rememberHome(UUID ownerId, String name, Location location) {
        verifiedHomes.computeIfAbsent(ownerId, ignored -> new ConcurrentHashMap<>()).put(name, location);
    }

    @Override
    public void close() {
        try {
            homeProtectionTask.cancel();
        } finally {
            try {
                unregisterListeners();
                scanNumber++;
                verifiedHomes.clear();
            } finally {
                delegate.close();
            }
        }
    }
}
