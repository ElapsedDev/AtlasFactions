package com.massivecraft.factions.gateway;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.PluginSettings;
import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.spi.TaskScheduler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public final class GatewayBridge implements AutoCloseable {

    private final FactionsPlugin plugin;
    private final List<Map<String, Object>> events = new ArrayList<>();
    private final List<Map<String, String>> grants = new ArrayList<>();
    private final Set<String> retired = new HashSet<>();
    private final Set<String> remaining = new LinkedHashSet<>();
    private Set<String> linked = Collections.emptySet();
    private Set<String> activePlayers = Collections.emptySet();
    private List<Map<String, Object>> ranking = Collections.emptyList();
    private GatewayTransport transport;
    private TaskScheduler.TaskHandle task;
    private CompletableFuture<GatewayTransport.Reply> pending;
    private GatewayBatch sent;
    private long retryAt;
    private long lastSuccess;
    private long gatewayOffset;
    private int failures;
    private boolean overflow;
    private boolean linksKnown;
    private boolean playerLinks;
    private boolean staffFeed;
    private boolean portalEnabled;
    private final GatewayPortal portal = new GatewayPortal();
    private boolean resetClock;
    private boolean snapshotReduced;

    public GatewayBridge(FactionsPlugin plugin) {
        this.plugin = plugin;
    }

    public synchronized void configure() {
        close();
        PluginSettings settings = AtlasConfig.getInstance().getPlugin();
        if (!settings.isGatewayEnabled()) return;
        if (settings.getGatewayTicks() < 2 || settings.getGatewayTicks() > 100
                || settings.getGatewayTimeout() < 1500 || settings.getGatewayTimeout() > 10000
                || settings.getGatewayQueue() < 1 || settings.getGatewayQueue() > 10000) {
            plugin.getLogger().warning("Gateway disabled. Check sync interval, timeout and queue size.");
            return;
        }
        try {
            transport = new GatewayTransport(settings, plugin.getDataFolder(), plugin.getManagedExecutors());
        } catch (IllegalArgumentException invalid) {
            plugin.getLogger().warning("Gateway disabled. Use an HTTPS origin or HTTP on 127.0.0.1.");
            return;
        }
        task = plugin.getTaskScheduler().runGlobalRepeating("gateway-sync", 1, settings.getGatewayTicks(), this::tick);
    }

    public synchronized boolean enabled() {
        return transport != null;
    }

    public synchronized boolean connected() {
        return lastSuccess > System.currentTimeMillis() - 15000 && failures == 0;
    }

    public synchronized boolean authorize(Faction faction, String scope, String hash) {
        if (transport == null) return false;
        if (!"read".equals(scope) && !"hooks".equals(scope) && !"revoke".equals(scope)) return false;
        String ref = GatewaySnapshot.reference(faction);
        if (ref == null) return false;
        if ("revoke".equals(scope)) {
            String identity = GatewayAuth.factionIdentity(ref);
            grants.removeIf(item -> identity.equals(GatewayAuth.factionIdentity(item.get("ref"))));
        }
        return queueGrant(ref, scope, hash);
    }

    public static void recheckPortal(FPlayer player, boolean quitting) {
        GatewayPortal.recheckOnline(player, quitting);
    }

    public synchronized Boolean togglePortal(FPlayer player, String option) {
        String ref = GatewaySnapshot.playerReference(player.getFaction(), player.getId());
        if (!portalEnabled || !connected() || !linked.contains(ref) || retired.contains(ref) || portal.binding(ref) == null
                || !activePlayers.contains(player.getId()) || player.isAlt()) return null;
        return portal.toggle(ref, player, option);
    }

    public synchronized void serverChat(FPlayer sender, String text) {
        if (portalEnabled && connected()) portal.recordServer(sender, text, false);
    }

    public synchronized void factionChat(FPlayer sender, Faction faction, String text) {
        if (portalEnabled && sender.getFaction() == faction) portal.record(sender, text, false);
    }

    public synchronized boolean linkPlayer(FPlayer player, String code) {
        return playerCode(player, code, false);
    }

    public synchronized boolean resetPlayer(FPlayer player, String code) {
        return playerCode(player, code, true);
    }

    private boolean playerCode(FPlayer player, String code, boolean reset) {
        if (!playerLinks || !connected() || player.isAlt() || !player.getFaction().isNormal()
                || !code.matches("[A-HJ-NP-Z2-9]{16}")) return false;
        String ref = GatewaySnapshot.playerReference(player.getFaction(), player.getId());
        if (retired.contains(ref) || awaitingApproval(ref)) return false;
        if (reset) {
            return linked.contains(ref) && activePlayers.contains(player.getId())
                    && queueGrant(ref, "reset", GatewayAuth.resetFingerprint(code));
        }
        if (linked.contains(ref)) return false;
        return queueGrant(ref, "player", GatewayAuth.linkFingerprint(code));
    }

    private boolean queueGrant(String ref, String scope, String hash) {
        if (grants.size() >= GatewayAuth.MAX_PENDING_GRANTS) return false;
        Map<String, String> request = new HashMap<>();
        request.put("ref", ref);
        request.put("id", UUID.randomUUID().toString());
        request.put("scope", scope);
        request.put("hash", hash);
        if ("player".equals(scope) || "reset".equals(scope)) {
            request.put("expires", Long.toString(System.currentTimeMillis() + gatewayOffset + 300000));
        }
        grants.add(request);
        return true;
    }

    public static void leaderDeparted(Faction faction, String leaderId) {
        FactionsPlugin owner = FactionsPlugin.getInstance();
        if (owner != null && faction != null && faction.isNormal()) {
            owner.getGateway().retire(GatewaySnapshot.reference(faction, leaderId));
        }
    }

    public static void playerDeparted(Faction faction, String playerId) {
        FactionsPlugin owner = FactionsPlugin.getInstance();
        if (owner != null && faction != null && faction.isNormal()) {
            owner.getGateway().retire(GatewaySnapshot.playerReference(faction, playerId));
        }
    }

    private synchronized void retire(String ref) {
        portal.retire(ref);
        if (transport == null) return;
        // A handover and handback can both happen before the next capture.
        boolean pendingApproval = grants.removeIf(item ->
                ref.equals(item.get("ref")) && !"revoke".equals(item.get("scope")));
        if (pendingApproval || linked.contains(ref) || !linksKnown) retired.add(ref);
        events.removeIf(event -> ref.equals(event.get("ref")));
    }

    public synchronized void ranking(List<Map<String, Object>> entries) {
        ranking = entries;
    }

    public static void publish(Faction faction, GatewayEvent type, String player, String detail) {
        FactionsPlugin owner = FactionsPlugin.getInstance();
        if (owner != null) owner.getGateway().record(faction, type, player, detail);
    }

    private synchronized void record(Faction faction, GatewayEvent type, String player, String detail) {
        if (transport == null || (linksKnown && linked.isEmpty() && grants.isEmpty())) return;
        String ref = GatewaySnapshot.reference(faction);
        if (ref == null || (linksKnown && !linked.contains(ref) && !awaitingApproval(ref))) return;
        if (events.size() >= AtlasConfig.getInstance().getPlugin().getGatewayQueue()) {
            if (!overflow) plugin.getLogger().warning("Gateway event queue full. Dropping new notifications.");
            overflow = true;
            return;
        }
        Map<String, Object> event = new HashMap<>();
        event.put("ref", ref);
        event.put("id", UUID.randomUUID().toString());
        event.put("time", GameTime.millis());
        event.put("observedAt", System.currentTimeMillis() + gatewayOffset);
        event.put("tag", faction.getTag());
        event.put("type", type.name());
        event.put("player", player == null ? "" : player);
        event.put("detail", detail == null ? "" : detail);
        events.add(event);
    }

    private boolean awaitingApproval(String ref) {
        for (Map<String, String> grant : grants) {
            if (ref.equals(grant.get("ref")) && !"revoke".equals(grant.get("scope"))) return true;
        }
        return false;
    }

    // Poll completion on the global owner. Neither Bukkit nor mutable gameplay objects enter the I/O lane.
    private synchronized void tick() {
        if (transport == null || System.currentTimeMillis() < retryAt) return;
        if (pending != null) {
            if (!pending.isDone()) return;
            GatewayTransport.Reply reply;
            try {
                reply = pending.join();
            } catch (CompletionException rejected) {
                reply = null;
            }
            pending = null;
            if (reply != null && reply.refs != null) acknowledge(reply);
            sent = null;
            if (reply == null || reply.incomplete) {
                if (reply != null && reply.resetClock) resetClock = true;
                long delay = reply != null && reply.retryMillis > 0
                        ? reply.retryMillis : (1000L << Math.min(failures, 5));
                retryAt = System.currentTimeMillis() + delay;
                if (failures++ == 0) {
                    plugin.getLogger().warning("Gateway sync failed. Check URL, clock, key and rate limits. Retrying.");
                }
                return;
            }
            if (failures > 0) plugin.getLogger().info("Gateway sync restored.");
            failures = 0;
            lastSuccess = System.currentTimeMillis();
            resetClock = false;
        }
        GatewayBatch batch = capture();
        sent = batch;
        GatewayTransport active = transport;
        pending = AsyncExecutor.supplyIo("gateway-sync", () -> active.exchange(batch));
    }

    private GatewayBatch capture() {
        if (!linksKnown || resetClock) {
            // Discover gateway time before sending any state, even on hosts with different clocks.
            return new GatewayBatch(0, Collections.emptyMap(), Collections.emptyList(),
                    Collections.emptyList(), Collections.emptyList(), null);
        }
        long captured = System.currentTimeMillis() + gatewayOffset;
        Map<String, Map<String, Object>> snapshots = new LinkedHashMap<>();
        if (remaining.isEmpty()) {
            for (String ref : retired) snapshots.put(ref, null);
            for (Map<String, String> grant : grants) snapshots.put(grant.get("ref"), null);
            for (String ref : linked) snapshots.put(ref, null);
        } else {
            for (String ref : remaining) snapshots.put(ref, null);
        }
        boolean locked = plugin.isLocked();
        snapshots.replaceAll((ref, ignored) -> {
            if (retired.contains(ref)) return null;
            Map<String, Object> view = GatewaySnapshot.capture(ref, locked);
            if (portalEnabled && view != null && portal.binding(ref) != null && activePlayers.contains(view.get("playerId"))) {
                view.put("portalBinding", portal.binding(ref));
                FPlayer player = GatewaySnapshot.member(ref);
                if (player != null) view.put("portal", portal.view(ref, player));
            }
            return view;
        });

        List<Map<String, String>> requests = new ArrayList<>();
        for (Map<String, String> grant : grants) {
            String ref = grant.get("ref");
            if (snapshots.containsKey(ref) && (!retired.contains(ref) || "revoke".equals(grant.get("scope")))) {
                requests.add(grant);
            }
        }
        List<Map<String, Object>> notifications = new ArrayList<>();
        for (Map<String, Object> event : events) {
            Object ref = event.get("ref");
            if (linked.contains(ref) && snapshots.get(ref) != null) notifications.add(event);
            if (notifications.size() == 100) break;
        }
        return new GatewayBatch(captured, snapshots, requests, notifications,
                AtlasConfig.getInstance().getFactionTop().isEnabled() ? ranking : Collections.emptyList(),
                staffFeed ? StaffSnapshot.capture() : null);
    }

    private void acknowledge(GatewayTransport.Reply reply) {
        if (reply.reducedSnapshot && !snapshotReduced) {
            plugin.getLogger().warning("Gateway omitted oversized faction data. Check member totals and descriptions.");
        }
        snapshotReduced = reply.reducedSnapshot;
        linked = new HashSet<>(reply.refs);
        activePlayers = reply.activePlayers == null ? Collections.emptySet() : reply.activePlayers;
        playerLinks = reply.playerLinks;
        staffFeed = reply.staffFeed;
        portalEnabled = reply.portalEnabled && reply.portalBindings != null
                && AtlasConfig.getInstance().getPlugin().isGatewayPortal();
        if (portalEnabled) {
            portal.retain(linked, activePlayers, reply.portalBindings);
            portal.finishChecks(plugin, reply.serverTime + System.currentTimeMillis() - reply.receivedAt);
            for (Map<String, String> action : reply.actions) {
                if (action == null || retired.contains(action.get("ref")) || !reply.completed.contains(action.get("ref"))) continue;
                portal.apply(plugin, action, reply.serverTime + System.currentTimeMillis() - reply.receivedAt);
            }
        } else {
            portal.clear();
        }
        gatewayOffset = reply.serverTime == 0 ? 0 : reply.serverTime - reply.receivedAt;
        if (sent.capturedAt != 0) {
            remaining.clear();
            remaining.addAll(sent.snapshots.keySet());
            remaining.removeAll(reply.completed);
            retired.removeIf(ref -> reply.completed.contains(ref) && sent.snapshots.get(ref) == null);
        }
        Set<String> accepted = new HashSet<>();
        for (Map<String, String> grant : sent.grants) {
            if (reply.completed.contains(grant.get("ref"))) accepted.add(grant.get("id"));
        }
        for (Map<String, Object> event : sent.events) {
            if (reply.completed.contains(event.get("ref"))) accepted.add((String) event.get("id"));
        }
        grants.removeIf(grant -> accepted.contains(grant.get("id")));
        Set<String> eligible = new HashSet<>(linked);
        for (Map<String, String> grant : grants) {
            if (!"revoke".equals(grant.get("scope"))) eligible.add(grant.get("ref"));
        }
        events.removeIf(event -> accepted.contains(event.get("id"))
                || !eligible.contains(event.get("ref")));
        if (!linksKnown) {
            retired.retainAll(linked);
            for (Map<String, Object> event : events) {
                event.put("observedAt", (long) event.get("observedAt") + gatewayOffset);
            }
            linksKnown = true;
        }
        overflow = false;
    }

    @Override
    public synchronized void close() {
        if (!events.isEmpty() || !grants.isEmpty() || !retired.isEmpty()) {
            plugin.getLogger().warning("Gateway stopping with unacknowledged requests. Verify pending API changes.");
        }
        if (task != null) task.cancel();
        if (transport != null) transport.close();
        task = null;
        transport = null;
        pending = null;
        sent = null;
        events.clear();
        grants.clear();
        retired.clear();
        portalEnabled = false;
        portal.clear();
        remaining.clear();
        resetClock = false;
        snapshotReduced = false;
        linksKnown = false;
        playerLinks = false;
        staffFeed = false;
        activePlayers = Collections.emptySet();
        linked = Collections.emptySet();
        ranking = Collections.emptyList();
        gatewayOffset = lastSuccess = retryAt = 0;
        failures = 0;
        overflow = false;
    }
}
