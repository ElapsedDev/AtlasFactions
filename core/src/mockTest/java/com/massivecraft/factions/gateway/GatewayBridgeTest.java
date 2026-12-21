package com.massivecraft.factions.gateway;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionBankAction;
import com.massivecraft.factions.modules.records.FactionPermissionAction;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.FactionChatMode;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GatewayBridgeTest extends GameplayTest {

    @TempDir Path directory;
    private final Gson gson = new Gson();
    private final HttpClient http = HttpClient.newHttpClient();
    private URI base;

    @Test
    void deploymentOverridesAreAbsentFromTheTestJvm() {
        for (String name : List.of("ATLAS_GATEWAY_KEY", "ATLAS_BIND", "ATLAS_PORT", "ATLAS_PRIVATE_PROXY",
                "ATLAS_TLS_PASSWORD", "ATLAS_STAFF_KEY", "ATLAS_PORTAL_KEY")) {
            assertFalse(System.getenv().containsKey(name), name);
        }
    }

    @Test
    void disabledByDefaultAndRefusesRemotePlaintextOrEmbeddedCredentials() {
        assertFalse(plugin.getGateway().enabled());
        assertThrows(IllegalArgumentException.class, () -> GatewayTransport.endpoint("http://example.org"));
        assertThrows(IllegalArgumentException.class, () -> GatewayTransport.endpoint("https://key@example.org"));
        assertThrows(IllegalArgumentException.class, () -> GatewayTransport.endpoint("http://127.0.0.1.example.org"));
        assertEquals("https://example.org/internal/v1/sync", GatewayTransport.endpoint("https://example.org").toString());
    }

    @Test
    void aChangeOfLeaderInvalidatesTheOldReferenceAndStatsArePrivateByDefault() {
        PlayerMock leader = player("Alice", Permission.CREATE);
        Faction faction = create(leader, "Ember");
        String ref = GatewaySnapshot.reference(faction);
        assertTrue(((MemoryFaction) faction).getDefenseChecks().isEmpty());
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("contributions"));
        assertTrue(((MemoryFaction) faction).getDefenseChecks().isEmpty());
        member(leader).setRole(Role.NORMAL);
        assertNull(GatewaySnapshot.capture(ref, false));
    }

    @Test
    void raidEndingDuringCaptureCannotAppearInBothActiveAndCompletedReports() throws Exception {
        ConfigurationTestFiles.set(plugin, "factions.yml", "raid-reports.gateway", true);
        AtlasConfig.getInstance().reload();
        Faction team = create(player("Alice", Permission.CREATE), "Ember");
        Faction attacker = create(player("Bob", Permission.CREATE), "Grove");
        MemoryFaction target = (MemoryFaction) Factions.getInstance().createFaction();
        target.setTag("River");
        team.startRaidTimer(attacker);
        target.startRaidTimer(team);
        String ref = GatewaySnapshot.reference(team);
        FutureTask<Map<String, Object>> capture = new FutureTask<>(() -> GatewaySnapshot.capture(ref, false));
        FutureTask<Void> end = new FutureTask<>(team::endRaidTimer, null);

        // Pause on the outgoing raid after capture has read the incoming one.
        synchronized (target.getRaidReports()) {
            Thread reader = Thread.ofPlatform().daemon().start(capture);
            awaitBlockedOrDone(reader);
            assertFalse(capture.isDone(), "Expected capture to reach the outgoing raid");
            awaitBlockedOrDone(Thread.ofPlatform().daemon().start(end));
        }
        JsonObject during = gson.toJsonTree(capture.get(5, TimeUnit.SECONDS)).getAsJsonObject();
        end.get(5, TimeUnit.SECONDS);
        assertTrue(during.get("raiding").getAsBoolean());
        assertEquals(2, during.getAsJsonArray("raids").size());
        assertEquals(0, during.getAsJsonArray("raidHistory").size());

        JsonObject after = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject();
        assertFalse(after.get("raiding").getAsBoolean());
        assertEquals(1, after.getAsJsonArray("raids").size());
        assertEquals("River", after.getAsJsonArray("raids").get(0).getAsJsonObject().get("defender").getAsString());
        assertEquals(1, after.getAsJsonArray("raidHistory").size());
        JsonObject other = gson.toJsonTree(GatewaySnapshot.capture(GatewaySnapshot.reference(attacker), false))
                .getAsJsonObject();
        assertEquals(0, other.getAsJsonArray("raids").size());
        assertEquals(after.getAsJsonArray("raidHistory"), other.getAsJsonArray("raidHistory"));
    }

    private static void awaitBlockedOrDone(Thread thread) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (thread.isAlive() && thread.getState() != Thread.State.BLOCKED) {
            assertTrue(System.nanoTime() < deadline, "Raid operation stalled");
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
        }
    }

    @Test
    void captureCanReadBothSidesWhileRaidEndWaitsToPublish() throws Exception {
        ConfigurationTestFiles.set(plugin, "factions.yml", "raid-reports.gateway", true);
        AtlasConfig.getInstance().reload();
        Faction team = create(player("Alice", Permission.CREATE), "Ember");
        Faction attacker = create(player("Bob", Permission.CREATE), "Grove");
        team.startRaidTimer(attacker);
        String ref = GatewaySnapshot.reference(team);
        String other = GatewaySnapshot.reference(attacker);
        FutureTask<Void> end = new FutureTask<>(team::endRaidTimer, null);
        FutureTask<List<Map<String, Object>>> capture = new FutureTask<>(() ->
                List.of(GatewaySnapshot.capture(ref, false), GatewaySnapshot.capture(other, false)));
        // The publisher holds the registry. Neither that lock nor the transition lock may stall capture.
        synchronized (plugin.getGateway()) {
            awaitBlockedOrDone(Thread.ofPlatform().daemon().start(end));
            assertFalse(end.isDone(), "Expected raid completion to wait for the bridge");
            Thread.ofPlatform().daemon().start(capture);
            for (Map<String, Object> side : capture.get(5, TimeUnit.SECONDS)) {
                assertEquals(false, side.get("raiding"));
                assertEquals(List.of(), side.get("raids"));
                assertEquals(1, ((List<?>) side.get("raidHistory")).size());
            }
        }
        end.get(5, TimeUnit.SECONDS);
    }

    @Test
    void competitionSharingIsOptInAndNeverExportsMemberIdentities() {
        PlayerMock leader = player("Alice", Permission.CREATE);
        MemoryFaction team = (MemoryFaction) create(leader, "Ember");
        Faction enemy = Factions.getInstance().createFaction();
        enemy.setTag("Grove");
        String ref = GatewaySnapshot.reference(team);
        long now = GameTime.millis();
        team.startRaidTimer(enemy);
        team.getRaidReports().hit(enemy, team, leader.getUniqueId(), now, 5);
        team.getTopHistory().record(now, 150, 1, 0, 5);
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("raids"));
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("topHistory"));
        ConfigurationTestFiles.set(plugin, "factions.yml", "raid-reports.gateway", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "factiontop-settings.history.gateway", true);
        AtlasConfig.getInstance().reload();
        Gson gson = new Gson();
        JsonObject snapshot = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject();
        assertEquals(1, snapshot.getAsJsonArray("raids").get(0).getAsJsonObject().get("hits").getAsInt());
        assertFalse(snapshot.toString().contains(leader.getUniqueId().toString()));
        assertEquals(150, snapshot.getAsJsonObject("topHistory").get("peak").getAsInt());
        team.endRaidTimer();
        snapshot = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject();
        assertEquals(0, snapshot.getAsJsonArray("raids").size());
        assertEquals(1, snapshot.getAsJsonArray("raidHistory").size());
        ConfigurationTestFiles.set(plugin, "factions.yml", "factiontop-settings.enabled", false);
        ConfigurationTestFiles.set(plugin, "factions.yml", "raid-reports.enabled", false);
        AtlasConfig.getInstance().reload();
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("raidHistory"));
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("topHistory"));
    }

    @Test
    void progressionExposesTheActualQuestPayoutUntilTheNextReset() {
        PlayerMock leader = player("Alice", Permission.CREATE);
        Faction faction = create(leader, "Ember");
        String ref = GatewaySnapshot.reference(faction);
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.enabled", true);
        AtlasConfig.getInstance().reload();
        faction.addPoints(Integer.MAX_VALUE - 1);
        Progression.record(faction, member(leader), ProgressSource.FISH, 10);
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.quests", List.of(
                Map.of("id", "catch", "name", "Fish", "source", "fish", "period", "daily",
                        "target", 15, "minimum-level", 0, "xp", 50, "points", 5)));
        AtlasConfig.getInstance().reload();
        JsonObject quest = firstQuest(ref);
        assertTrue(quest.get("complete").getAsBoolean());
        assertEquals(10, quest.get("target").getAsInt());
        assertEquals(20, quest.get("rewardXp").getAsInt());
        assertEquals(1, quest.get("points").getAsInt());
        advance(Duration.ofDays(1));
        quest = firstQuest(ref);
        assertFalse(quest.get("complete").getAsBoolean());
        assertEquals(15, quest.get("target").getAsInt());
        assertEquals(55, quest.get("rewardXp").getAsInt());
        assertEquals(5, quest.get("points").getAsInt());
    }

    private JsonObject firstQuest(String ref) {
        return gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject()
                .getAsJsonObject("progression").getAsJsonArray("quests").get(0).getAsJsonObject();
    }

    @Test
    void progressionSnapshotOmitsSecretObjectivesCommandTemplatesAndContributorIds() {
        PlayerMock leader = player("Alice", Permission.CREATE, Permission.PERKS, Permission.PERKS_MANAGE);
        Faction faction = create(leader, "Ember");
        String ref = GatewaySnapshot.reference(faction);
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.achievements.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.achievements.entries", List.of(
                Map.of("id", "watch", "name", "Watch", "tier", "Bronze", "source", "wall-checks",
                        "target", 3, "points", 2, "xp", 60),
                Map.of("id", "secret", "name", "Surprise", "tier", "Gold", "source", "wall-checks",
                        "target", 20, "points", 10, "xp", 10, "hidden", true),
                Map.of("id", "catch", "name", "Catch", "tier", "Gold", "source", "fish",
                        "target", 20, "points", 10, "xp", 10, "commands", List.of("private-reward <player>"))));
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.perks.enabled", true);
        AtlasConfig.getInstance().reload();
        Progression.record(faction, member(leader), ProgressSource.WALL_CHECKS, 3);
        dispatch(leader, "perks activate watchtower");
        JsonObject shared = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject()
                .getAsJsonObject("progression");
        assertEquals(2, shared.getAsJsonArray("achievements").size());
        assertTrue(shared.getAsJsonArray("achievements").get(0).getAsJsonObject().get("complete").getAsBoolean());
        assertFalse(shared.toString().contains("secret"));
        assertFalse(shared.toString().contains("private-reward"));
        assertFalse(shared.toString().contains(member(leader).getId()));
        assertEquals(1, shared.get("perkSlots").getAsInt());
        assertTrue(shared.getAsJsonArray("perks").get(0).getAsJsonObject().get("active").getAsBoolean());
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.gateway", false);
        AtlasConfig.getInstance().reload();
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("progression"));
    }

    @Test
    void progressIsOptInAndIndividualXpRequiresBothSharingSettings() {
        PlayerMock leader = player("Alice", Permission.CREATE);
        Faction faction = create(leader, "Ember");
        String id = member(leader).getId();
        String ref = GatewaySnapshot.reference(faction);
        assertFalse(GatewaySnapshot.capture(ref, false).containsKey("progression"));
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.enabled", true);
        AtlasConfig.getInstance().reload();
        Progression.record(faction, member(leader), ProgressSource.FISH, 10);
        JsonObject snapshot = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject();
        JsonObject shared = snapshot.getAsJsonObject("progression");
        assertEquals(40, shared.get("xp").getAsInt());
        assertEquals(100, shared.get("nextLevelXp").getAsInt());
        JsonObject quest = shared.getAsJsonArray("quests").get(1).getAsJsonObject();
        assertTrue(quest.get("complete").getAsBoolean());
        assertEquals(1, quest.get("streak").getAsInt());
        assertFalse(snapshot.toString().contains(id));
        ConfigurationTestFiles.set(plugin, "config.yml", "gateway.member-stats", true);
        AtlasConfig.getInstance().reload();
        advance(Duration.ofDays(1));
        snapshot = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject();
        assertEquals(20, snapshot.getAsJsonObject("contributions").getAsJsonObject(id).get("progression-xp").getAsInt());
        assertFalse(snapshot.getAsJsonObject("progression").getAsJsonArray("quests")
                .get(1).getAsJsonObject().get("complete").getAsBoolean());
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.gateway", false);
        AtlasConfig.getInstance().reload();
        snapshot = gson.toJsonTree(GatewaySnapshot.capture(ref, false)).getAsJsonObject();
        assertFalse(snapshot.has("progression"));
        assertFalse(snapshot.getAsJsonObject("contributions").getAsJsonObject(id).has("progression-xp"));
    }

    @Test
    void playerResetCodeAndUnavailableMessagesSurviveReloadAsSeparateValues() {
        String originalCode = TL.COMMAND_LINK_RESET.getDefault();
        String originalUnavailable = TL.COMMAND_LINK_RESET_UNAVAILABLE.getDefault();
        try {
            ConfigurationTestFiles.set(plugin, "messages.yml", "COMMAND.LINK.RESET.CODE", "Use <code>");
            ConfigurationTestFiles.set(plugin, "messages.yml", "COMMAND.LINK.RESET.UNAVAILABLE", "Wait for sync");
            plugin.initializeMessages();
            plugin.initializeMessages();
            assertEquals("Use example", TL.COMMAND_LINK_RESET.toString(new Refactor("<code>", "example")));
            assertEquals("Wait for sync", TL.COMMAND_LINK_RESET_UNAVAILABLE.toString());
        } finally {
            TL.COMMAND_LINK_RESET.setDefault(originalCode);
            TL.COMMAND_LINK_RESET_UNAVAILABLE.setDefault(originalUnavailable);
        }
    }

    @Test
    void portalChecksGamePermissionsConsentHistoryAndLeadership() {
        ConfigurationTestFiles.set(plugin, "config.yml", "gateway.web-chat", true);
        AtlasConfig.getInstance().reload();
        PlayerMock alice = player("Alice", Permission.CREATE, Permission.API, Permission.LINK, Permission.CHAT,
                Permission.DESCRIPTION, Permission.PERMISSIONS);
        Faction team = create(alice, "Ember");
        PlayerMock bob = player("Bob", Permission.LINK, Permission.CHAT);
        member(bob).setFaction(team, false);
        member(bob).setRole(Role.NORMAL);
        GatewayPortal portal = new GatewayPortal();
        String ref = GatewaySnapshot.playerReference(team, member(alice).getId());
        String other = GatewaySnapshot.playerReference(team, member(bob).getId());
        Map<String, String> bindings = Map.of(ref, GatewayAuth.fingerprint(ref), other, GatewayAuth.fingerprint(other));
        Set<String> players = Set.of(member(alice).getId(), member(bob).getId());
        portal.retain(bindings.keySet(), players, bindings);
        assertNull(portal.toggle(other, member(bob), "control"));
        assertTrue(portal.toggle(ref, member(alice), "control"));
        assertTrue(portal.toggle(ref, member(alice), "chat"));
        String session = portal.view(ref, member(alice)).get("session").toString();
        long now = System.currentTimeMillis();
        Map<String, String> edit = new HashMap<>();
        edit.put("ref", ref);
        edit.put("session", session);
        edit.put("role", "");
        edit.put("permission", "");
        edit.put("type", "description");
        edit.put("value", "Building together");
        edit.put("id", UUID.randomUUID().toString());
        edit.put("expires", Long.toString(now + 15000));
        portal.apply(plugin, edit, now);
        assertEquals("Building together", team.getDescription());
        edit.put("id", UUID.randomUUID().toString());
        edit.put("type", "chat");
        edit.put("value", "Hello Ember");
        portal.apply(plugin, edit, now + 2500);
        String chat = messages(bob);
        assertTrue(chat.contains("[Web]") && chat.contains("Hello Ember"));
        assertFalse(portal.view(other, member(bob)).containsKey("messages"));
        assertTrue(portal.toggle(other, member(bob), "chat"));
        for (int i = 0; i < 25; i++) portal.record(member(alice), "Message " + i, false);
        assertEquals(20, ((List<?>) portal.view(other, member(bob)).get("messages")).size());
        assertFalse(portal.toggle(other, member(bob), "chat"));
        assertFalse(portal.view(other, member(bob)).containsKey("messages"));
        edit.put("id", UUID.randomUUID().toString());
        edit.put("type", "permission");
        edit.put("role", "NORMAL");
        edit.put("permission", "BUILD");
        edit.put("value", "DENY");
        portal.apply(plugin, edit, now + 5000);
        assertEquals(true, ((Map<?, ?>) portal.view(ref, member(alice)).get("receipt")).get("ok"));
        FactionPermissionAction record = (FactionPermissionAction) Records.getInstance()
                .getRecords(team, FactionAction.PERMISSION).get(0);
        assertEquals(member(alice).getId(), record.getUUID());
        member(alice).setRole(Role.NORMAL);
        edit.put("id", UUID.randomUUID().toString());
        edit.put("type", "description");
        edit.put("role", "");
        edit.put("permission", "");
        edit.put("value", "Changed");
        portal.apply(plugin, edit, now + 7500);
        assertEquals("Building together", team.getDescription());
        portal.retire(ref);
        portal.retain(bindings.keySet(), players, bindings);
        assertEquals(false, portal.view(ref, member(alice)).get("chat"));
    }

    @Test
    void offlineLeaderEditsSurviveRestartButNeverTransferToAnotherLinkOrLeader() {
        PlayerMock alice = player("Alice", Permission.CREATE, Permission.API, Permission.LINK, Permission.OPEN,
                Permission.DESCRIPTION, Permission.PERMISSIONS);
        Faction team = create(alice, "Ember");
        String playerId = member(alice).getId();
        String ref = GatewaySnapshot.playerReference(team, playerId);
        Map<String, String> link = Map.of(ref, GatewayAuth.fingerprint(UUID.randomUUID().toString()));
        GatewayPortal portal = new GatewayPortal();
        portal.retain(link.keySet(), Set.of(playerId), link);
        assertTrue(portal.toggle(ref, member(alice), "control"));
        assertTrue(portal.toggle(ref, member(alice), "faction"));
        assertTrue(alice.disconnect());
        portal.clear();
        reloadPlayers(team);
        portal.retain(link.keySet(), Set.of(playerId), link);
        FPlayer leader = FPlayers.getInstance().getById(playerId);
        Map<String, Object> restored = portal.view(ref, leader);
        assertEquals(true, restored.get("publicFaction"));
        assertEquals(true, restored.get("control"));
        assertEquals(false, restored.get("online"));
        String session = (String) restored.get("session");
        long now = System.currentTimeMillis();
        portal.apply(plugin, edit(ref, session, now, "description", "New home"), now);
        assertFalse("New home".equals(team.getDescription()));
        portal.finishChecks(plugin, now + 10);
        assertEquals("New home", team.getDescription());
        team.setOpen(false);
        portal.apply(plugin, edit(ref, session, now, "open", "yes"), now + 2500);
        portal.finishChecks(plugin, now + 2510);
        assertTrue(team.getOpen());
        team.setPermission(Role.NORMAL, PermissableAction.BUILD, Access.ALLOW);
        portal.apply(plugin, edit(ref, session, now, "permission", "DENY"), now + 5000);
        portal.finishChecks(plugin, now + 5010);
        assertEquals(Access.DENY, team.getAccess(Role.NORMAL, PermissableAction.BUILD));
        FactionPermissionAction record = (FactionPermissionAction) Records.getInstance()
                .getRecords(team, FactionAction.PERMISSION).get(0);
        assertEquals(playerId, record.getUUID());
        portal.apply(plugin, edit(ref, session, now, "open", "no"), now + 7500);
        portal.finishChecks(plugin, now + 16000);
        assertTrue(team.getOpen());
        portal.apply(plugin, edit(ref, session, now + 17000, "open", "no"), now + 17000);
        leader.setRole(Role.NORMAL);
        portal.finishChecks(plugin, now + 17010);
        assertTrue(team.getOpen());
        leader.setRole(Role.LEADER);
        assertEquals(false, portal.view(ref, leader).get("control"));
        assertEquals(false, portal.view(ref, leader).get("publicFaction"));
    }

    @Test
    void offlineChangesAreLimitedToTheOriginalApprovalAndCurrentLink() {
        PlayerMock alice = player("Alice", Permission.CREATE, Permission.API, Permission.LINK, Permission.DESCRIPTION);
        alice.addAttachment(plugin, Permission.OPEN.node, false);
        Faction team = create(alice, "Ember");
        FPlayer leader = member(alice);
        String ref = GatewaySnapshot.playerReference(team, leader.getId());
        GatewayPortal portal = new GatewayPortal();
        portal.retain(Set.of(ref), Set.of(leader.getId()), Map.of(ref, GatewayAuth.fingerprint("first")));
        assertTrue(portal.toggle(ref, leader, "control"));
        assertTrue(portal.toggle(ref, leader, "profile"));
        assertTrue(alice.disconnect());
        String session = (String) portal.view(ref, leader).get("session");
        long now = System.currentTimeMillis();
        team.setOpen(false);
        portal.apply(plugin, edit(ref, session, now, "open", "yes"), now);
        portal.finishChecks(plugin, now + 10);
        assertFalse(team.getOpen());
        portal.apply(plugin, edit(ref, session, now, "description", "Unconfirmed"), now + 2500);
        portal.retain(Set.of(ref), Set.of(leader.getId()), Map.of(ref, GatewayAuth.fingerprint("second")));
        portal.finishChecks(plugin, now + 2510);
        assertFalse("Unconfirmed".equals(team.getDescription()));
        assertEquals(false, portal.view(ref, leader).get("publicProfile"));
        assertEquals(false, portal.view(ref, leader).get("control"));
    }

    @Test
    void serverChatCrossesFactionsOnlyWithIndependentConsentAndPermission() {
        ConfigurationTestFiles.set(plugin, "config.yml", "gateway.server-chat", true);
        ConfigurationTestFiles.set(plugin, "config.yml", "gateway.web-chat", true);
        AtlasConfig.getInstance().reload();
        PlayerMock alice = player("Alice", Permission.CREATE, Permission.LINK, Permission.CHAT, Permission.WEBCHAT_SERVER);
        PlayerMock bob = player("Bob", Permission.CREATE, Permission.LINK, Permission.CHAT);
        Faction ember = create(alice, "Ember");
        Faction tide = create(bob, "Tide");
        String ref = GatewaySnapshot.playerReference(ember, member(alice).getId());
        String other = GatewaySnapshot.playerReference(tide, member(bob).getId());
        GatewayPortal portal = new GatewayPortal();
        Map<String, String> links = Map.of(ref, GatewayAuth.fingerprint(ref), other, GatewayAuth.fingerprint(other));
        portal.retain(links.keySet(), Set.of(member(alice).getId(), member(bob).getId()), links);
        assertTrue(portal.toggle(ref, member(alice), "chat"));
        assertFalse(portal.view(ref, member(alice)).containsKey("serverMessages"));
        assertNull(portal.toggle(other, member(bob), "serverchat"));
        assertTrue(portal.toggle(ref, member(alice), "serverchat"));
        String session = portal.view(ref, member(alice)).get("session").toString();
        long now = System.currentTimeMillis();
        portal.apply(plugin, edit(ref, session, now, "serverchat", "Hello Tide"), now);
        assertTrue(messages(bob).contains("[Web] Alice: Hello Tide"));
        member(bob).ignore(member(alice).getId());
        portal.apply(plugin, edit(ref, session, now, "serverchat", "Ignored"), now + 2500);
        assertFalse(messages(bob).contains("Ignored"));
        member(alice).ignore(member(bob).getId());
        portal.recordServer(member(bob), "Ignored reply", false);
        member(alice).unignore(member(bob).getId());
        portal.recordServer(member(bob), "Hi Ember", false);
        Map<String, Object> view = portal.view(ref, member(alice));
        assertEquals(3, ((List<?>) view.get("serverMessages")).size());
        assertTrue(((List<?>) view.get("messages")).isEmpty());
        assertFalse(portal.view(other, member(bob)).containsKey("serverMessages"));
        alice.addAttachment(plugin, Permission.WEBCHAT_SERVER.node, false);
        assertFalse(portal.view(ref, member(alice)).containsKey("serverMessages"));
        portal.apply(plugin, edit(ref, session, now, "serverchat", "Denied"), now + 5000);
        assertEquals(false, ((Map<?, ?>) portal.view(ref, member(alice)).get("receipt")).get("ok"));
        assertFalse(portal.toggle(ref, member(alice), "serverchat"));
        assertEquals(true, portal.view(ref, member(alice)).get("chat"));
    }

    @Test
    void installedLuckPermsWithNoWorkingAdapterCannotFallBackToSavedGrants() {
        PlayerMock alice = player("Alice", Permission.CREATE, Permission.API, Permission.LINK, Permission.OPEN);
        Faction team = create(alice, "Ember");
        team.setOpen(false);
        FPlayer leader = member(alice);
        String ref = GatewaySnapshot.playerReference(team, leader.getId());
        GatewayPortal portal = new GatewayPortal();
        portal.retain(Set.of(ref), Set.of(leader.getId()), Map.of(ref, GatewayAuth.fingerprint(ref)));
        assertTrue(portal.toggle(ref, leader, "control"));
        assertTrue(alice.disconnect());
        MockBukkit.createMockPlugin("LuckPerms");
        String session = (String) portal.view(ref, leader).get("session");
        long now = System.currentTimeMillis();
        portal.apply(plugin, edit(ref, session, now, "open", "yes"), now);
        portal.finishChecks(plugin, now + 10);
        assertFalse(team.getOpen());
        assertEquals(false, ((Map<?, ?>) portal.view(ref, leader).get("receipt")).get("ok"));
    }

    private Map<String, String> edit(String ref, String session, long now, String type, String value) {
        boolean permission = type.equals("permission");
        return Map.of("id", UUID.randomUUID().toString(), "ref", ref, "session", session, "type", type,
                "value", value, "expires", Long.toString(now + 15000), "role", permission ? "NORMAL" : "",
                "permission", permission ? "BUILD" : "");
    }

    @Test
    void linkedOfflineChatUsesSignedSyncAndRequiresBothApprovals() throws Exception {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            base = URI.create("http://127.0.0.1:" + socket.getLocalPort());
        }
        Files.writeString(directory.resolve("gateway.properties"), "port=" + base.getPort() + "\n");
        String service = GatewayAuth.fingerprint(UUID.randomUUID().toString());
        ProcessBuilder builder = new ProcessBuilder(new File(System.getProperty("java.home"), "bin/java").getPath(),
                "-jar", System.getProperty("gateway.jar")).directory(directory.toFile());
        builder.environment().put("ATLAS_PORTAL_KEY", service);
        Process gateway = builder.start();
        try {
            start(gateway);
            Files.copy(directory.resolve("gateway.key"), plugin.getDataFolder().toPath().resolve("gateway.key"));
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.enabled", true);
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.url", base.toString());
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.portal", true);
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.web-chat", true);
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.server-chat", true);
            AtlasConfig.getInstance().reload();
            plugin.reconfigureTasks();
            PlayerMock alice = player("Alice", Permission.CREATE);
            Faction team = create(alice, "Ember");
            PlayerMock bob = player("Bob", Permission.LINK, Permission.CHAT, Permission.WEBCHAT_SERVER);
            member(bob).setFaction(team, false);
            member(bob).setRole(Role.NORMAL);
            await(() -> plugin.getGateway().connected());
            dispatch(bob, "link");
            Matcher code = Pattern.compile("[A-HJ-NP-Z2-9]{16}").matcher(messages(bob));
            assertTrue(code.find());
            HttpRequest link = HttpRequest.newBuilder(base.resolve("/v1/player/link"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(Map.of("code", code.group())))).build();
            JsonObject credentials = new JsonObject();
            await(() -> {
                HttpResponse<String> response = http.send(link, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 201) return false;
                credentials.add("token", gson.fromJson(response.body(), JsonObject.class).get("token"));
                return true;
            });
            String bearer = "Bearer " + credentials.get("token").getAsString();
            HttpRequest profile = HttpRequest.newBuilder(base.resolve("/v1/player")).header("Authorization", bearer)
                    .header("X-Atlas-Portal", service).header("X-Atlas-Chat", "1").build();
            await(() -> portalView(profile) != null);
            assertFalse(portalView(profile).get("canChat").getAsBoolean());
            dispatch(bob, "link profile");
            dispatch(bob, "link serverchat");
            assertTrue(messages(bob).contains("public server chat is now enabled"));
            await(() -> portalView(profile).get("canServerChat").getAsBoolean());
            assertFalse(portalView(profile).get("canChat").getAsBoolean());
            member(alice).setChatMode(FactionChatMode.FACTION);
            server.getPluginManager().callEvent(new AsyncPlayerChatEvent(false, alice, "Private",
                    new HashSet<>(server.getOnlinePlayers())));
            member(alice).setChatMode(FactionChatMode.PUBLIC);
            AsyncPlayerChatEvent cancelled = new AsyncPlayerChatEvent(false, alice, "Cancelled",
                    new HashSet<>(server.getOnlinePlayers()));
            cancelled.setCancelled(true);
            server.getPluginManager().callEvent(cancelled);
            server.getPluginManager().callEvent(new AsyncPlayerChatEvent(false, alice, "Restricted",
                    new HashSet<>(Set.of(alice))));
            server.getPluginManager().callEvent(new AsyncPlayerChatEvent(false, alice, "Public",
                    new HashSet<>(server.getOnlinePlayers())));
            await(() -> portalView(profile).getAsJsonArray("serverMessages").size() > 0);
            JsonArray history = portalView(profile).getAsJsonArray("serverMessages");
            assertEquals(1, history.size());
            assertEquals("Public", history.get(0).getAsJsonObject().get("text").getAsString());
            dispatch(bob, "link chat");
            await(() -> portalView(profile).get("canChat").getAsBoolean());
            String session = portalView(profile).get("session").getAsString();
            assertTrue(bob.disconnect());
            HttpRequest.Builder action = HttpRequest.newBuilder(base.resolve("/v1/player/action"))
                    .header("Authorization", bearer).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(Map.of(
                            "type", "chat", "value", "Checking in", "session", session))));
            assertEquals(403, http.send(action.build(), HttpResponse.BodyHandlers.discarding()).statusCode());
            action.header("X-Atlas-Portal", service);
            assertEquals(403, http.send(action.build(), HttpResponse.BodyHandlers.discarding()).statusCode());
            action.header("X-Atlas-Chat", "1");
            assertEquals(202, http.send(action.build(), HttpResponse.BodyHandlers.discarding()).statusCode());
            await(() -> messages(alice).contains("Checking in"));
            await(() -> portalView(profile).getAsJsonArray("messages").size() == 1);
            assertTrue(portalView(profile).getAsJsonObject("receipt").get("ok").getAsBoolean());
            member(alice).setChatMode(FactionChatMode.FACTION);
            AsyncPlayerChatEvent reply = new AsyncPlayerChatEvent(false, alice, "Welcome back",
                    new HashSet<>(server.getOnlinePlayers()));
            server.getPluginManager().callEvent(reply);
            assertTrue(reply.isCancelled());
            await(() -> portalView(profile).getAsJsonArray("messages").size() == 2);
            JsonObject latest = portalView(profile).getAsJsonArray("messages").get(1).getAsJsonObject();
            assertFalse(latest.get("web").getAsBoolean());
            assertEquals("Welcome back", latest.get("text").getAsString());

            reloadPlayers(team);
            await(() -> {
                JsonObject restored = portalView(profile);
                return restored != null && !session.equals(restored.get("session").getAsString());
            });
            JsonObject restored = portalView(profile);
            assertTrue(restored.get("publicProfile").getAsBoolean());
            assertTrue(restored.get("canChat").getAsBoolean());
            assertTrue(restored.get("serverChat").getAsBoolean());
            assertFalse(restored.get("canServerChat").getAsBoolean());
            assertFalse(restored.has("serverMessages"));
            assertEquals(0, restored.getAsJsonArray("messages").size());
            assertFalse(restored.has("receipt"));
            assertEquals(403, http.send(action.build(), HttpResponse.BodyHandlers.discarding()).statusCode());
        } finally {
            plugin.getGateway().close();
            gateway.destroy();
            if (!gateway.waitFor(5, TimeUnit.SECONDS)) gateway.destroyForcibly();
        }
    }

    private void reloadPlayers(Faction team) {
        plugin.getGateway().close();
        FPlayers.getInstance().save(true);
        FPlayers.getInstance().load();
        team.refreshFPlayers();
        plugin.getGateway().configure();
    }

    private JsonObject portalView(HttpRequest profile) throws Exception {
        HttpResponse<String> response = http.send(profile, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return gson.fromJson(response.body(), JsonObject.class).getAsJsonObject("portal");
    }

    @Test
    void playerCodeBindsOnlyTheIssuingMemberAndLeavingRetiresAccess() throws Exception {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            base = URI.create("http://127.0.0.1:" + socket.getLocalPort());
        }
        Files.writeString(directory.resolve("gateway.properties"), "port=" + base.getPort() + "\n");
        Process gateway = new ProcessBuilder(new File(System.getProperty("java.home"), "bin/java").getPath(),
                "-jar", System.getProperty("gateway.jar")).directory(directory.toFile()).start();
        try {
            start(gateway);
            Files.copy(directory.resolve("gateway.key"), plugin.getDataFolder().toPath().resolve("gateway.key"));
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.enabled", true);
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.url", base.toString());
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.member-stats", true);
            ConfigurationTestFiles.set(plugin, "factions.yml", "progression.enabled", true);
            AtlasConfig.getInstance().reload();
            plugin.reconfigureTasks();
            PlayerMock leader = player("Alice", Permission.CREATE);
            Faction team = create(leader, "Ember");
            PlayerMock bob = player("Bob", Permission.LINK);
            member(bob).setFaction(team, false);
            member(bob).setRole(Role.RECRUIT);
            await(() -> plugin.getGateway().connected());
            Pattern pattern = Pattern.compile("[A-HJ-NP-Z2-9]{16}");
            dispatch(leader, "link");
            assertFalse(pattern.matcher(messages(leader)).find());
            dispatch(bob, "link reset");
            assertFalse(pattern.matcher(messages(bob)).find());
            dispatch(bob, "link");
            Matcher match = pattern.matcher(messages(bob));
            assertTrue(match.find());
            HttpRequest exchange = HttpRequest.newBuilder(base.resolve("/v1/player/link"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(Map.of("code", match.group())))).build();
            JsonObject approved = new JsonObject();
            await(() -> {
                HttpResponse<String> response = http.send(exchange, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 201) return false;
                approved.add("token", gson.fromJson(response.body(), JsonObject.class).get("token"));
                return true;
            });
            String token = approved.get("token").getAsString();
            assertEquals(401, http.send(exchange, HttpResponse.BodyHandlers.discarding()).statusCode());
            assertEquals(403, read(token).statusCode());
            HttpRequest profile = HttpRequest.newBuilder(base.resolve("/v1/player"))
                    .header("Authorization", "Bearer " + token).build();
            JsonObject view = gson.fromJson(http.send(profile, HttpResponse.BodyHandlers.ofString()).body(), JsonObject.class);
            assertEquals(member(bob).getId(), view.get("playerId").getAsString());
            assertEquals("Bob", view.get("name").getAsString());
            assertTrue(view.has("progression") && view.has("totals"));
            assertFalse(view.has("contributions") || view.has("walls") || view.has("raids"));
            StringBuilder code = new StringBuilder();
            await(() -> {
                dispatch(bob, "link reset");
                Matcher reset = pattern.matcher(messages(bob));
                if (!reset.find()) return false;
                code.append(reset.group());
                return true;
            });
            HttpRequest reset = HttpRequest.newBuilder(base.resolve("/v1/player/reset"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(Map.of("code", code.toString(),
                            "binding", GatewayAuth.fingerprint(token), "playerId", member(bob).getId())))).build();
            await(() -> {
                HttpResponse<String> response = http.send(reset, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 201) return false;
                approved.add("token", gson.fromJson(response.body(), JsonObject.class).get("token"));
                return true;
            });
            assertEquals(401, http.send(reset, HttpResponse.BodyHandlers.discarding()).statusCode());
            assertEquals(401, http.send(profile, HttpResponse.BodyHandlers.discarding()).statusCode());
            HttpRequest renewed = HttpRequest.newBuilder(base.resolve("/v1/player"))
                    .header("Authorization", "Bearer " + approved.get("token").getAsString()).build();
            assertEquals(200, http.send(renewed, HttpResponse.BodyHandlers.discarding()).statusCode());
            member(bob).resetFactionData();
            member(bob).setFaction(team, false);
            await(() -> http.send(renewed, HttpResponse.BodyHandlers.discarding()).statusCode() == 401);
        } finally {
            gateway.destroyForcibly();
            gateway.waitFor(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void staffFeedRequiresThePrivateServiceAndWorksWithoutAnOnlineReviewer() throws Exception {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            base = URI.create("http://127.0.0.1:" + socket.getLocalPort());
        }
        Files.writeString(directory.resolve("gateway.properties"), "port=" + base.getPort() + "\n");
        ProcessBuilder builder = new ProcessBuilder(new File(System.getProperty("java.home"), "bin/java").getPath(),
                "-jar", System.getProperty("gateway.jar")).directory(directory.toFile());
        String service = GatewayAuth.fingerprint(java.util.UUID.randomUUID().toString());
        builder.environment().put("ATLAS_STAFF_KEY", service);
        Process gateway = builder.start();
        try {
            start(gateway);
            Files.copy(directory.resolve("gateway.key"), plugin.getDataFolder().toPath().resolve("gateway.key"));
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.enabled", true);
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.url", base.toString());
            ConfigurationTestFiles.set(plugin, "factions.yml", "raid-reports.gateway", true);
            AtlasConfig.getInstance().reload();
            plugin.reconfigureTasks();
            PlayerMock leader = player("Alice", Permission.CREATE, Permission.API);
            Faction defender = create(leader, "Ember");
            Faction attacker = create(player("Bob", Permission.CREATE), "Grove");
            defender.startRaidTimer(attacker);
            await(() -> plugin.getGateway().connected());
            HttpRequest.Builder read = HttpRequest.newBuilder(base.resolve("/v1/staff/raids"));
            assertEquals(403, http.send(read.build(), HttpResponse.BodyHandlers.discarding()).statusCode());
            HttpRequest wrong = read.copy().header("X-Atlas-Staff", GatewayAuth.fingerprint(service)).build();
            assertEquals(403, http.send(wrong, HttpResponse.BodyHandlers.discarding()).statusCode());
            read.header("X-Atlas-Staff", service);
            await(() -> http.send(read.build(), HttpResponse.BodyHandlers.discarding()).statusCode() == 200);
            HttpResponse<String> report = http.send(read.build(), HttpResponse.BodyHandlers.ofString());
            JsonObject view = gson.fromJson(report.body(), JsonObject.class);
            assertFalse(view.has("name"));
            assertFalse(view.has("playerId"));
            assertEquals(1, view.getAsJsonArray("raids").size());
            assertFalse(view.toString().contains(leader.getUniqueId().toString()));
            defender.endRaidTimer();
            await(() -> {
                HttpResponse<String> response = http.send(read.build(), HttpResponse.BodyHandlers.ofString());
                JsonArray raids = gson.fromJson(response.body(), JsonObject.class).getAsJsonArray("raids");
                return raids.size() == 1 && raids.get(0).getAsJsonObject().get("ended").getAsLong() > 0;
            });
            HttpRequest faction = read.copy().uri(base.resolve("/v1/faction")).build();
            assertEquals(401, http.send(faction, HttpResponse.BodyHandlers.discarding()).statusCode());
            HttpRequest old = read.copy().uri(base.resolve("/v1/staff/session"))
                    .POST(HttpRequest.BodyPublishers.noBody()).build();
            assertEquals(404, http.send(old, HttpResponse.BodyHandlers.discarding()).statusCode());
            ConfigurationTestFiles.set(plugin, "factions.yml", "raid-reports.gateway", false);
            AtlasConfig.getInstance().reload();
            await(() -> {
                HttpResponse<String> response = http.send(read.build(), HttpResponse.BodyHandlers.ofString());
                return response.statusCode() == 200 && !gson.fromJson(response.body(), JsonObject.class).has("raids");
            });
        } finally {
            gateway.destroyForcibly();
            gateway.waitFor(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void pairsWithPackagedGatewaySyncsChecksAndInvalidatesRevokedCredentials() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            port = socket.getLocalPort();
        }
        base = URI.create("http://127.0.0.1:" + port);
        Files.writeString(directory.resolve("gateway.properties"), "port=" + port + "\n");
        ProcessBuilder process = new ProcessBuilder(new File(System.getProperty("java.home"), "bin/java").getPath(),
                "-jar", System.getProperty("gateway.jar")).directory(directory.toFile()).redirectErrorStream(true);
        Process gateway = process.start();
        try {
            JsonObject key = start(gateway);
            String token = key.get("token").getAsString();
            String fingerprint = key.get("fingerprint").getAsString();
            assertEquals(401, read(token).statusCode());
            Files.copy(directory.resolve("gateway.key"), plugin.getDataFolder().toPath().resolve("gateway.key"));
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.enabled", true);
            ConfigurationTestFiles.set(plugin, "config.yml", "gateway.url", base.toString());
            ConfigurationTestFiles.set(plugin, "factions.yml", "progression.enabled", true);
            ConfigurationTestFiles.set(plugin, "factions.yml", "wall-checks.require-location", false);
            AtlasConfig.getInstance().reload();
            plugin.reconfigureTasks();

            PlayerMock leader = player("Alice", Permission.CREATE, Permission.API, Permission.CHECK_WALLS);
            Faction faction = create(leader, "Ember");
            PlayerMock recruit = player("Bob", Permission.API);
            member(recruit).setFaction(faction, false);
            member(recruit).setRole(Role.RECRUIT);
            dispatch(recruit, "api read " + fingerprint);
            dispatch(leader, "api hooks " + fingerprint);
            await(() -> plugin.getGateway().connected());
            assertEquals(401, read(token).statusCode());
            dispatch(leader, "api read " + fingerprint);
            await(() -> read(token).statusCode() == 200);
            assertFalse(messages(leader).contains(token));
            assertEquals("Ember", snapshot(token).get("tag").getAsString());
            dispatch(leader, "check walls");
            await(() -> snapshot(token).getAsJsonObject("walls").has("lastCheck"));
            assertEquals(5, snapshot(token).getAsJsonObject("progression").get("xp").getAsInt());
            long checked = snapshot(token).getAsJsonObject("walls").get("lastCheck").getAsLong();
            dispatch(leader, "check walls");
            ticks(10);
            assertEquals(checked, snapshot(token).getAsJsonObject("walls").get("lastCheck").getAsLong());
            dispatch(leader, "api revoke");
            await(() -> read(token).statusCode() == 401);

            JsonObject next = start(gateway);
            String replacement = next.get("token").getAsString();
            dispatch(leader, "api read " + next.get("fingerprint").getAsString());
            await(() -> read(replacement).statusCode() == 200);
            // No scheduler tick between the two transfers. The final reference alone is unchanged.
            member(leader).setRole(Role.COLEADER);
            member(recruit).setRole(Role.LEADER);
            member(recruit).setRole(Role.RECRUIT);
            member(leader).setRole(Role.LEADER);
            await(() -> read(replacement).statusCode() == 401);
            gateway.destroy();
            assertTrue(gateway.waitFor(10, TimeUnit.SECONDS));
            await(() -> !plugin.getGateway().connected());
            assertEquals("Ember", member(leader).getFaction().getTag());
        } finally {
            gateway.destroyForcibly();
            gateway.waitFor(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void dutyNotificationsOnlyExposeBatchCountsForAcceptedChanges() throws Exception {
        PlayerMock leader = player("Alice", Permission.CREATE, Permission.TASKS, Permission.TASKS_MANAGE);
        Faction team = create(leader, "Ember");
        PlayerMock builder = player("Bob", Permission.TASKS, Permission.ATTENDANCE);
        member(builder).setFaction(team, false);
        String ref = GatewaySnapshot.reference(team);
        List<String> events = new CopyOnWriteArrayList<>();
        HttpServer receiver = receiver();
        receiver.createContext("/internal/v1/sync", exchange -> {
            readBatch(exchange).getAsJsonArray("events").forEach(event -> {
                JsonObject row = event.getAsJsonObject();
                events.add(row.get("type").getAsString() + "/" + row.get("player").getAsString()
                        + "/" + row.get("detail").getAsString());
            });
            reply(exchange, List.of(ref));
        });
        receiver.start();
        try {
            ConfigurationTestFiles.set(plugin, "factions.yml", "duties.gateway", true);
            configure(receiver);
            await(() -> plugin.getGateway().connected());
            dispatch(leader, "tasks assign Bob 10 normal Private job");
            dispatch(builder, "tasks submit 1");
            dispatch(leader, "tasks return 1");
            dispatch(builder, "tasks submit 1");
            dispatch(leader, "tasks approve 1");
            dispatch(leader, "tasks approve 1");
            dispatch(leader, "tasks event Bob 0 1 Private location");
            dispatch(builder, "attendance checkin 2");
            dispatch(leader, "tasks assign all 5 high Refill");
            dispatch(leader, "tasks cancel 3");
            await(() -> events.size() >= 9);
            assertEquals(List.of("TASK_ASSIGNED//1", "TASK_SUBMITTED//1", "TASK_RETURNED//1",
                    "TASK_SUBMITTED//1", "TASK_COMPLETED//1", "TASK_ASSIGNED//1", "EVENT_CHECKED_IN//1",
                    "TASK_ASSIGNED//2", "TASK_CANCELLED//1"), events);
        } finally {
            receiver.stop(0);
        }
    }

    @Test
    void unblockingALiveFactionKeepsApplicationsOpenWithoutSendingAClosure() throws Exception {
        PlayerMock leader = player("Alice", Permission.CREATE, Permission.RECRUIT, Permission.RECRUIT_MANAGE, Permission.INVITE);
        PlayerMock staff = player("Staff", Permission.RECRUIT_ADMIN);
        PlayerMock guest = player("Bob", Permission.APPLY);
        String ref = GatewaySnapshot.reference(create(leader, "Ember"));
        List<String> events = new CopyOnWriteArrayList<>();
        HttpServer receiver = receiver();
        receiver.createContext("/internal/v1/sync", exchange -> {
            readBatch(exchange).getAsJsonArray("events").forEach(event ->
                    events.add(event.getAsJsonObject().get("type").getAsString()));
            reply(exchange, List.of(ref));
        });
        receiver.start();
        try {
            ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.gateway", true);
            configure(receiver);
            await(() -> plugin.getGateway().connected());
            dispatch(leader, "recruit edit role PvPer");
            dispatch(leader, "recruit open");
            dispatch(staff, "recruitadmin unblock faction Ember");
            dispatch(guest, "apply Ember PvPer | Daily");
            await(() -> events.size() >= 2);
            assertEquals(List.of("RECRUITMENT_OPENED", "APPLICATION_RECEIVED"), events);

            dispatch(staff, "recruitadmin remove faction Ember");
            await(() -> events.size() >= 3);
            assertEquals(List.of("RECRUITMENT_OPENED", "APPLICATION_RECEIVED", "RECRUITMENT_CLOSED"), events);
        } finally {
            receiver.stop(0);
        }
    }

    @Test
    void buffersEventsUntilFirstAuthenticatedLinkDiscoveryAndFiltersOtherFactions() throws Exception {
        Faction linked = create(player("Alice", Permission.CREATE), "Ember");
        Faction other = create(player("Bob", Permission.CREATE), "Frost");
        String ref = GatewaySnapshot.reference(linked);
        List<String> events = new CopyOnWriteArrayList<>();
        HttpServer receiver = receiver();
        receiver.createContext("/internal/v1/sync", exchange -> {
            JsonObject body = gson.fromJson(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8),
                    JsonObject.class);
            body.getAsJsonArray("events").forEach(event -> events.add(event.getAsJsonObject().get("ref").getAsString()));
            reply(exchange, List.of(ref));
        });
        receiver.start();
        try {
            configure(receiver);
            GatewayBridge.publish(linked, GatewayEvent.WALLS_CHECKED, "Alice", "");
            GatewayBridge.publish(other, GatewayEvent.ALERT, "Bob", "");
            await(() -> plugin.getGateway().connected());
            await(() -> !events.isEmpty());
            assertEquals(List.of(ref), events);
        } finally {
            receiver.stop(0);
        }
    }

    @Test
    void pendingApprovalsBufferUntilConfirmedAndDiscardRejectedEvents() throws Exception {
        PlayerMock leader = player("Alice", Permission.CREATE, Permission.API, Permission.API_HOOKS);
        PlayerMock other = player("Bob", Permission.CREATE, Permission.API, Permission.API_HOOKS);
        Faction accepted = create(leader, "Ember");
        Faction rejected = create(other, "Frost");
        String ref = GatewaySnapshot.reference(accepted);
        List<String> delivered = new CopyOnWriteArrayList<>();
        CountDownLatch approved = new CountDownLatch(1);
        AtomicBoolean linked = new AtomicBoolean();
        HttpServer receiver = receiver();
        receiver.createContext("/internal/v1/sync", exchange -> {
            JsonObject body = readBatch(exchange);
            if (!body.getAsJsonArray("grants").isEmpty()) {
                linked.set(true);
                approved.countDown();
            }
            body.getAsJsonArray("events").forEach(item -> delivered.add(item.getAsJsonObject().get("ref").getAsString()));
            reply(exchange, linked.get() ? List.of(ref) : List.of());
        });
        receiver.start();
        try {
            configure(receiver);
            await(() -> plugin.getGateway().connected());
            dispatch(leader, "api hooks " + GatewayAuth.fingerprint("accepted"));
            dispatch(other, "api hooks " + GatewayAuth.fingerprint("rejected"));
            // Let the server commit the approvals without polling the response on the next game tick.
            for (int i = 0; i < 50 && approved.getCount() != 0; i++) {
                ticks(5);
                approved.await(50, TimeUnit.MILLISECONDS);
            }
            assertEquals(0, approved.getCount());
            GatewayBridge.publish(accepted, GatewayEvent.ALERT, "Alice", "ready");
            GatewayBridge.publish(rejected, GatewayEvent.ALERT, "Bob", "private");
            await(() -> !delivered.isEmpty());
            assertEquals(List.of(ref), delivered);
        } finally {
            receiver.stop(0);
        }
    }

    @Test
    void rateLimitedPageResumesBeforeAlreadyAcceptedPagesWithFreshState() throws Exception {
        Faction first = create(player("Alice", Permission.CREATE), "Ember");
        Faction second = create(player("Bob", Permission.CREATE), "Frost");
        String alpha = GatewaySnapshot.reference(first);
        String beta = GatewaySnapshot.reference(second);
        first.setDescription("a".repeat(2300000));
        second.setDescription("b".repeat(2300000));
        List<String> pages = new CopyOnWriteArrayList<>();
        List<String> tags = new CopyOnWriteArrayList<>();
        HttpServer receiver = receiver();
        receiver.createContext("/internal/v1/sync", exchange -> {
            JsonObject snapshots = readBatch(exchange).getAsJsonObject("snapshots");
            if (!snapshots.isEmpty()) {
                String ref = snapshots.keySet().iterator().next();
                tags.add(snapshots.getAsJsonObject(ref).get("tag").getAsString());
                pages.add(ref);
                if (pages.size() == 2) {
                    exchange.getResponseHeaders().add("Retry-After", "1");
                    exchange.sendResponseHeaders(429, -1);
                    exchange.close();
                    return;
                }
            }
            reply(exchange, List.of(alpha, beta));
        });
        receiver.start();
        try {
            configure(receiver);
            await(() -> pages.size() >= 2);
            Faction delayed = pages.get(1).equals(alpha) ? first : second;
            delayed.setTag("Dusk");
            await(() -> pages.size() >= 3);
            assertFalse(pages.get(0).equals(pages.get(1)));
            assertEquals(pages.get(1), pages.get(2));
            assertEquals("Dusk", tags.get(2));
        } finally {
            receiver.stop(0);
        }
    }

    private JsonObject readBatch(HttpExchange exchange) throws IOException {
        return gson.fromJson(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8), JsonObject.class);
    }

    @Test
    void largeSyncPreservesFactionsAndSendsControlRequestsOnlyOnce() throws Exception {
        List<JsonObject> received = new CopyOnWriteArrayList<>();
        HttpServer receiver = receiver();
        receiver.createContext("/internal/v1/sync", exchange -> {
            byte[] bytes = exchange.getRequestBody().readAllBytes();
            if (bytes.length > 4194304) {
                exchange.sendResponseHeaders(413, -1);
                exchange.close();
                return;
            }
            received.add(gson.fromJson(new String(bytes, StandardCharsets.UTF_8), JsonObject.class));
            reply(exchange, List.of("1:alpha", "2:beta"));
        });
        receiver.start();
        try {
            GatewayTransport transport = configure(receiver);
            String stats = "x".repeat(2300000);
            GatewayBatch batch = new GatewayBatch(
                    Map.of("1:alpha", Map.of("contributions", stats), "2:beta", Map.of("contributions", stats)),
                    List.of(Map.of("ref", "1:alpha", "scope", "revoke")),
                    List.of(Map.of("ref", "2:beta", "type", "ALERT")), List.of());
            assertNotNull(transport.exchange(batch));
            assertEquals(2, received.size());
            assertEquals(1, received.stream().mapToInt(item -> item.getAsJsonArray("grants").size()).sum());
            assertEquals(1, received.stream().mapToInt(item -> item.getAsJsonArray("events").size()).sum());
            for (JsonObject item : received) {
                assertEquals(batch.capturedAt, item.get("capturedAt").getAsLong());
                JsonObject snapshots = item.getAsJsonObject("snapshots");
                assertEquals(1, snapshots.size());
                item.getAsJsonArray("events").forEach(event ->
                        assertTrue(snapshots.has(event.getAsJsonObject().get("ref").getAsString())));
                item.getAsJsonArray("grants").forEach(grant ->
                        assertTrue(snapshots.has(grant.getAsJsonObject().get("ref").getAsString())));
            }

            received.clear();
            GatewayBatch largeRoster = new GatewayBatch(
                    Map.of("1:alpha", Map.of("tag", "Alpha", "contributions", stats + stats)),
                    batch.grants, List.of(), List.of());
            assertTrue(transport.exchange(largeRoster).reducedSnapshot);
            JsonObject snapshot = received.get(0).getAsJsonObject("snapshots").getAsJsonObject("1:alpha");
            assertEquals("Alpha", snapshot.get("tag").getAsString());
            assertFalse(snapshot.has("contributions"));
            assertEquals(1, received.get(0).getAsJsonArray("grants").size());
        } finally {
            receiver.stop(0);
        }
    }

    @Test
    void responseProgressCannotExtendTheTotalSyncDeadline() throws Exception {
        HttpServer receiver = receiver();
        receiver.createContext("/internal/v1/sync", exchange -> {
            exchange.getRequestBody().readAllBytes();
            byte[] body = signedReply(exchange, List.of());
            exchange.sendResponseHeaders(200, body.length);
            try {
                for (byte value : body) {
                    exchange.getResponseBody().write(value);
                    exchange.getResponseBody().flush();
                    Thread.sleep(250);
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        receiver.start();
        try {
            GatewayTransport transport = configure(receiver);
            long start = System.nanoTime();
            assertNull(transport.exchange(new GatewayBatch(Map.of(), List.of(), List.of(), List.of())));
            assertTrue(System.nanoTime() - start < TimeUnit.MILLISECONDS.toNanos(2500));
        } finally {
            receiver.stop(0);
        }
    }

    private HttpServer receiver() throws Exception {
        return HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    }

    private GatewayTransport configure(HttpServer receiver) throws Exception {
        Files.writeString(plugin.getDataFolder().toPath().resolve("gateway.key"), GatewayAuth.fingerprint("mock sync"));
        ConfigurationTestFiles.set(plugin, "config.yml", "gateway.enabled", true);
        ConfigurationTestFiles.set(plugin, "config.yml", "gateway.timeout-ms", 1500);
        ConfigurationTestFiles.set(plugin, "config.yml", "gateway.url", "http://127.0.0.1:" + receiver.getAddress().getPort());
        AtlasConfig.getInstance().reload();
        plugin.reconfigureTasks();
        return new GatewayTransport(AtlasConfig.getInstance().getPlugin(), plugin.getDataFolder(), plugin.getManagedExecutors());
    }

    private byte[] signedReply(HttpExchange exchange, List<String> refs) {
        byte[] body = gson.toJson(Map.of("refs", refs)).getBytes(StandardCharsets.UTF_8);
        long stamp = Long.parseLong(exchange.getRequestHeaders().getFirst("X-Atlas-Timestamp"));
        exchange.getResponseHeaders().add("X-Atlas-Signature",
                GatewayAuth.sign(GatewayAuth.fingerprint("mock sync"), "reply", stamp, body));
        return body;
    }

    private void reply(HttpExchange exchange, List<String> refs) throws IOException {
        byte[] body = signedReply(exchange, refs);
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    @Test
    void publishesCommittedEventsOnlyAndWithholdsCoordinates() throws Exception {
        PlayerMock leader = player("Alice", Permission.CREATE, Permission.CHECK_WALLS, Permission.CHECK_BUFFERS,
                Permission.ALERT, Permission.PING, Permission.RALLY_SET, Permission.RALLY_CLEAR,
                Permission.INVITE, Permission.RECRUIT_MANAGE, Permission.RECRUIT, Permission.APPLICATIONS,
                Permission.PERKS, Permission.PERKS_MANAGE);
        Faction faction = create(leader, "Ember");
        String ref = GatewaySnapshot.reference(faction);
        List<String> recorded = new CopyOnWriteArrayList<>();
        List<String> locations = new CopyOnWriteArrayList<>();
        HttpServer receiver = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        receiver.createContext("/internal/v1/sync", exchange -> {
            byte[] request = exchange.getRequestBody().readAllBytes();
            JsonObject body = gson.fromJson(new String(request, StandardCharsets.UTF_8), JsonObject.class);
            body.getAsJsonArray("events").forEach(element -> {
                JsonObject event = element.getAsJsonObject();
                String type = event.get("type").getAsString();
                if (type.equals("PING") || type.equals("RALLY_SET")) locations.add(event.get("detail").getAsString());
                recorded.add(type);
            });
            reply(exchange, List.of(ref));
        });
        receiver.start();
        try {
            ConfigurationTestFiles.set(plugin, "factions.yml", "wall-checks.require-location", false);
            ConfigurationTestFiles.set(plugin, "factions.yml", "buffer-checks.require-location", false);
            ConfigurationTestFiles.set(plugin, "factions.yml", "raid-reports.gateway", true);
            ConfigurationTestFiles.set(plugin, "factions.yml", "recruitment.gateway", true);
            ConfigurationTestFiles.set(plugin, "factions.yml", "progression.enabled", true);
            ConfigurationTestFiles.set(plugin, "factions.yml", "progression.achievements.enabled", true);
            ConfigurationTestFiles.set(plugin, "factions.yml", "progression.achievements.entries", List.of(
                    Map.of("id", "level-one", "name", "Outpost", "source", "level", "tier", "Bronze",
                            "target", 1, "points", 2, "xp", 0)));
            ConfigurationTestFiles.set(plugin, "factions.yml", "progression.perks.enabled", true);
            ConfigurationTestFiles.set(plugin, "factions.yml", "progression.perks.change-cooldown-seconds", 0);
            ConfigurationTestFiles.set(plugin, "factions.yml", "progression.quests",
                    List.of(Map.of("id", "watch", "name", "Watch", "source", "wall-checks", "period", "daily",
                            "target", 1, "minimum-level", 0, "points", 2, "xp", 95)));
            configure(receiver);
            await(() -> plugin.getGateway().connected());
            dispatch(leader, "recruit edit role PvPer");
            dispatch(leader, "recruit open");
            PlayerMock applicant = player("Applicant", Permission.APPLY);
            dispatch(applicant, "apply Ember PvPer | Daily");
            dispatch(leader, "applications decline Applicant");
            dispatch(leader, "recruit close");
            dispatch(leader, "recruit close");
            dispatch(leader, "check walls");
            dispatch(leader, "check walls");
            dispatch(leader, "check buffers");
            dispatch(leader, "perks activate watchtower");
            dispatch(leader, "perks activate watchtower");
            dispatch(leader, "perks reset");
            dispatch(leader, "perks reset");
            dispatch(leader, "alert #unknown");
            dispatch(leader, "alert Take cover");
            dispatch(leader, "ping");
            dispatch(leader, "rally set");
            faction.startRaidTimer(Factions.getInstance().createFaction());
            faction.endRaidTimer();
            faction.endRaidTimer();
            MemberActivity.bank(faction, new FactionBankAction(leader, 5, true, FactionBankAction.Type.MONEY));
            PlayerMock recruit = player("Bob", Permission.JOIN, Permission.JOIN_ANY);
            dispatch(recruit, "join Ember");
            assertEquals(Role.RECRUIT, member(recruit).getRole());
            member(recruit).setRole(Role.MODERATOR);
            member(recruit).setRole(Role.RECRUIT);
            member(recruit).resetFactionData();
            advance(Duration.ofMinutes(31));
            ticks(45);
            await(() -> recorded.contains("BUFFERS_OVERDUE"));
            for (String type : new String[] {"WALLS_CHECKED", "BUFFERS_CHECKED", "WALLS_OVERDUE", "BUFFERS_OVERDUE",
                    "LEVEL_UP", "QUEST_COMPLETED", "ACHIEVEMENT_UNLOCKED", "PERK_ACTIVATED", "PERKS_RESET",
                    "RECRUITMENT_OPENED", "RECRUITMENT_CLOSED", "APPLICATION_RECEIVED", "APPLICATION_UPDATED",
                    "ALERT", "PING", "RALLY_SET", "RAID_ENDED", "BANK", "MEMBER_JOINED", "PROMOTED", "DEMOTED", "MEMBER_LEFT"}) {
                assertEquals(1, Collections.frequency(recorded, type), type);
            }
            assertEquals(Arrays.asList("", ""), locations);
        } finally {
            receiver.stop(0);
        }
    }

    private JsonObject start(Process gateway) throws Exception {
        for (int i = 0; i < 200; i++) {
            if (!gateway.isAlive()) throw new AssertionError("Gateway stopped during startup");
            try {
                HttpRequest request = HttpRequest.newBuilder(base.resolve("/v1/keys"))
                        .POST(HttpRequest.BodyPublishers.noBody()).timeout(Duration.ofSeconds(2)).build();
                HttpResponse<String> result = http.send(request, HttpResponse.BodyHandlers.ofString());
                assertEquals(201, result.statusCode());
                return gson.fromJson(result.body(), JsonObject.class);
            } catch (java.net.ConnectException startup) {
                Thread.sleep(50);
            }
        }
        throw new AssertionError("Gateway startup timed out");
    }

    private HttpResponse<String> read(String token) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(base.resolve("/v1/faction"))
                .timeout(Duration.ofSeconds(2)).header("Authorization", "Bearer " + token).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private JsonObject snapshot(String token) throws Exception {
        return gson.fromJson(read(token).body(), JsonObject.class);
    }

    private void await(Condition condition) throws Exception {
        for (int i = 0; i < 100; i++) {
            ticks(5);
            Thread.sleep(25);
            if (condition.ready()) return;
        }
        throw new AssertionError("Gateway did not reach expected state");
    }

    private interface Condition {
        boolean ready() throws Exception;
    }
}
