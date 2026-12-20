package com.massivecraft.factions.integration.essentialsx.v2;

import com.earth2me.essentials.ITarget;
import com.earth2me.essentials.LocationTarget;
import net.ess3.api.events.teleport.PreTeleportEvent;
import net.ess3.api.events.teleport.TeleportWarmupEvent;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.BiPredicate;

final class BackTeleportListener implements Listener {

    private final BiPredicate<Player, Location> takeRequest;
    private final BiPredicate<Player, Location> blocked;
    private final Map<UUID, ITarget> warmups = new ConcurrentHashMap<>();
    private final Map<UUID, PendingLandings> landings = new ConcurrentHashMap<>();
    private final Map<PlayerTeleportEvent, Location> originalDestinations = new ConcurrentHashMap<>();

    BackTeleportListener(BiPredicate<Player, Location> takeRequest, BiPredicate<Player, Location> blocked) {
        this.takeRequest = takeRequest;
        this.blocked = blocked;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWarmup(TeleportWarmupEvent event) {
        if (event.isAsynchronous() || event.getTeleportCause() != TeleportCause.COMMAND
                || !(event.getTarget() instanceof LocationTarget)) return;
        trackWarmup(event.getTeleportee().getBase(), event.getTarget(), event.isCancelled());
    }

    void trackWarmup(Player player, ITarget target, boolean cancelled) {
        if (player != null && takeRequest.test(player, target.getLocation()) && !cancelled) {
            warmups.put(player.getUniqueId(), target);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTeleport(PreTeleportEvent event) {
        if (event.isAsynchronous() || event.getTeleportCause() != TeleportCause.COMMAND
                || !(event.getTarget() instanceof LocationTarget)) return;
        Player player = event.getTeleportee().getBase();
        if (player == null) return;

        if (shouldBlock(player, event.getTarget())) event.setCancelled(true);
    }

    boolean shouldBlock(Player player, ITarget target) {
        // EssentialsX carries the same target through a warmup. Equal coordinates alone do not identify a request.
        UUID id = player.getUniqueId();
        boolean personal = warmups.get(id) == target && warmups.remove(id, target);
        if (personal && blocked.test(player, target.getLocation())) return true;

        // Either command can start its chunk load first.
        landings.computeIfAbsent(id, ignored -> new PendingLandings()).add(target, personal);
        return false;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCancelledTeleport(PreTeleportEvent event) {
        if (event.isAsynchronous() || !event.isCancelled()) return;
        Player player = event.getTeleportee().getBase();
        if (player != null) forgetTarget(player.getUniqueId(), event.getTarget());
    }

    void forgetTarget(UUID id, ITarget target) {
        PendingLandings pending = landings.get(id);
        if (pending != null) pending.cancel(target);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void identifyLanding(PlayerTeleportEvent event) {
        if (event.getCause() != TeleportCause.COMMAND || event.getTo() == null) return;
        PendingLandings pending = landings.get(event.getPlayer().getUniqueId());
        if (pending != null && pending.hasTargets()) originalDestinations.put(event, event.getTo().clone());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLanding(PlayerTeleportEvent event) {
        Location original = originalDestinations.remove(event);
        if (original == null) return;

        PendingLandings pending = landings.get(event.getPlayer().getUniqueId());
        if (pending == null) return;
        if (event.isCancelled()) {
            pending.cancelWarp(original);
            return;
        }
        if (!pending.requiresCheck(original)) return;

        // Match the provider's destination, then check any redirect made by another listener.
        if (event.getTo() == null || blocked.test(event.getPlayer(), event.getTo())) event.setCancelled(true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        warmups.remove(event.getPlayer().getUniqueId());
        landings.remove(event.getPlayer().getUniqueId());
    }

    private static final class PendingLandings {
        private final Deque<Landing> targets = new ArrayDeque<>();
        private int ambiguousArrivals;

        synchronized void add(ITarget target, boolean personal) {
            prune();
            targets.addFirst(new Landing(target, personal));
        }

        synchronized void cancel(ITarget target) {
            targets.removeIf(landing -> landing.target == target);
            prune();
        }

        synchronized boolean hasTargets() {
            prune();
            return !targets.isEmpty();
        }

        synchronized void cancelWarp(Location original) {
            prune();
            // A cancelled landing must never consume a personal return. Retire the
            // exact warp first, or its possible safe relocations if no exact match exists.
            for (Iterator<Landing> iterator = targets.iterator(); iterator.hasNext();) {
                Landing landing = iterator.next();
                if (!landing.personal && landing.target.getLocation().equals(original)) {
                    iterator.remove();
                    return;
                }
            }
            targets.removeIf(landing -> !landing.personal && landing.matchesSafeBlock(original));
        }

        synchronized boolean requiresCheck(Location to) {
            prune();
            Landing exact = null;
            Landing candidate = null;
            int matches = 0;
            boolean personal = false;
            for (Landing landing : targets) {
                if (landing.target.getLocation().equals(to)) {
                    if (exact == null) exact = landing;
                } else if (!landing.matchesSafeBlock(to)) {
                    continue;
                }
                matches++;
                candidate = landing;
                personal |= landing.personal;
            }
            if (matches == 0) return false;

            // An exact warp belongs to its provider. A warp can also be moved onto the
            // saved /back block, so an exact personal match alone cannot retire the guard.
            if (exact != null && !exact.personal) {
                targets.remove(exact);
                personal = false;
            } else if (matches == 1) {
                targets.remove(candidate);
            } else {
                // Bukkit supplies no request ID. Protect all plausible arrivals until
                // the overlapping requests have finished, regardless of landing order.
                ambiguousArrivals++;
            }
            if (ambiguousArrivals >= targets.size()) {
                targets.clear();
                ambiguousArrivals = 0;
            }
            return personal;
        }

        private void prune() {
            if (targets.removeIf(Landing::expired)) ambiguousArrivals = 0;
        }
    }

    private static final class Landing {
        private final ITarget target;
        private final boolean personal;
        private final long started = System.nanoTime();

        private Landing(ITarget target, boolean personal) {
            this.target = target;
            this.personal = personal;
        }

        private boolean expired() {
            return System.nanoTime() - started > TimeUnit.SECONDS.toNanos(30);
        }

        private boolean matchesSafeBlock(Location to) {
            Location saved = target.getLocation();
            // EssentialsX preserves the requested facing when centering a safe landing.
            if (saved.getWorld() != to.getWorld() || saved.getYaw() != to.getYaw()
                    || saved.getPitch() != to.getPitch()) return false;

            // The search covers three blocks around the target and up to 48 blocks east.
            int dx = to.getBlockX() - saved.getBlockX();
            int dz = to.getBlockZ() - saved.getBlockZ();
            boolean nearby = Math.abs(dx) <= 3 && Math.abs(dz) <= 3;
            boolean east = dx > 3 && dx <= 48 && dz == 0;
            return (nearby || east) && to.getX() == to.getBlockX() + 0.5 && to.getZ() == to.getBlockZ() + 0.5;
        }
    }
}
