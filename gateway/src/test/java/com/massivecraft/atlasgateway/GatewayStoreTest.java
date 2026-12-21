package com.massivecraft.atlasgateway;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.massivecraft.factions.gateway.GatewayAuth;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GatewayStoreTest {

    @TempDir Path directory;
    private final long now = System.currentTimeMillis();
    private final String hash = GatewayAuth.fingerprint(GatewayConfig.randomKey());
    private final GatewayConfig config = config();

    private GatewayConfig config() {
        Properties properties = new Properties();
        properties.setProperty("target.audit", "https://example.org/events");
        GatewayConfig settings = new GatewayConfig(properties);
        settings.signingKeys.put("audit", GatewayConfig.randomKey());
        return settings;
    }

    private JsonObject batch() {
        JsonObject batch = new JsonObject();
        batch.add("snapshots", Json.GSON.toJsonTree(Map.of("alpha", Map.of("tag", "Alpha"))));
        batch.add("top", new JsonArray());
        batch.add("events", new JsonArray());
        batch.add("grants", new JsonArray());
        return batch;
    }

    private GatewayStore.Client pair(GatewayStore store) throws Exception {
        JsonObject batch = batch();
        batch.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of("id", "approve", "ref", "alpha", "hash", hash, "scope", "hooks")));
        store.sync(batch, now, now);
        return store.authenticate(hash, now);
    }

    @Test
    void privateRaidFeedRequiresOptInAndFreshSignedData() throws Exception {
        JsonObject batch = batch();
        batch.add("staff", Json.GSON.toJsonTree(Map.of("raids", List.of(), "private", "not published")));
        try (GatewayStore store = new GatewayStore(directory.resolve("public.db"), config)) {
            store.sync(batch, now, now);
            assertEquals(503, assertThrows(ApiError.class, () -> store.staffSnapshot(now)).status);
        }
        GatewayConfig enabled = new GatewayConfig(new Properties(), GatewayConfig.randomKey());
        try (GatewayStore store = new GatewayStore(directory.resolve("private.db"), enabled)) {
            assertTrue(store.sync(batch, now, now).get("staffFeed").getAsBoolean());
            assertEquals("{\"raids\":[]}", store.staffSnapshot(now).toString());
            long stale = now + enabled.staleMillis + 1;
            assertEquals(503, assertThrows(ApiError.class, () -> store.staffSnapshot(stale)).status);
            store.sync(batch(), stale, stale);
            assertEquals(503, assertThrows(ApiError.class, () -> store.staffSnapshot(stale)).status);
        }
    }

    @Test
    void portalSeparatesPublicFieldsChatAndOneTimeDelivery() throws Exception {
        var enabled = new GatewayConfig(new Properties(), null, GatewayConfig.randomKey());
        try (GatewayStore store = new GatewayStore(directory.resolve("portal.db"), enabled)) {
            String player = java.util.UUID.randomUUID().toString();
            String ref = "1:20:player-" + player;
            JsonObject batch = batch();
            String session = java.util.UUID.randomUUID().toString();
            JsonObject portal = Json.GSON.toJsonTree(Map.of("session", session, "role", "LEADER",
                    "control", true, "chat", true, "messages", List.of("private"), "description", "Hello",
                    "open", true, "publicProfile", false, "publicFaction", false)).getAsJsonObject();
            JsonObject view = Json.GSON.toJsonTree(Map.of("playerId", player, "name", "Ash", "tag", "Ember",
                    "members", 3, "points", 10)).getAsJsonObject();
            portal.add("controls", Json.GSON.toJsonTree(Map.of("description", true, "open", false, "permissions", false)));
            view.add("portal", portal);
            batch.getAsJsonObject("snapshots").add(ref, view);
            String link = GatewayConfig.randomKey();
            batch.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of("id", "link", "ref", ref, "scope", "player",
                    "hash", GatewayAuth.linkFingerprint(link), "expires", Long.toString(now + 300000))));
            store.sync(batch, now, now);
            String token = store.exchangePlayerCode(link, now).get("token").getAsString();
            var client = store.authenticate(GatewayAuth.fingerprint(token), now);
            assertFalse(store.portal(client, true, now).has("portal"));
            JsonObject bindings = store.sync(batch, now + 1, now + 1).getAsJsonObject("portalBindings");
            view.add("portalBinding", bindings.get(ref));
            store.sync(batch, now + 2, now + 2);
            assertFalse(store.portal(client, true, now).has("portalBinding"));
            assertFalse(store.faction(client, now).getAsJsonObject().has("portal"));
            assertFalse(store.portal(client, false, now).toString().contains("private"));
            assertTrue(store.portal(client, true, now).toString().contains("private"));
            assertEquals(0, store.directory(now).getAsJsonArray("players").size());
            assertEquals(0, store.directory(now).getAsJsonArray("factions").size());
            JsonObject send = Json.GSON.toJsonTree(Map.of("type", "chat", "value", "Hello", "session", session))
                    .getAsJsonObject();
            assertThrows(ApiError.class, () -> store.submit(client, send, false, now));
            JsonObject serverSend = send.deepCopy();
            serverSend.addProperty("type", "serverchat");
            assertEquals(403, assertThrows(ApiError.class, () -> store.submit(client, serverSend, true, now)).status);
            portal.addProperty("serverChatAvailable", true);
            portal.addProperty("serverChat", true);
            portal.addProperty("serverChatAllowed", false);
            portal.add("serverMessages", Json.GSON.toJsonTree(List.of("public line")));
            store.sync(batch, now + 3, now + 3);
            assertFalse(store.portal(client, true, now).toString().contains("public line"));
            portal.addProperty("serverChatAllowed", true);
            store.sync(batch, now + 4, now + 4);
            assertFalse(store.portal(client, false, now).toString().contains("public line"));
            assertTrue(store.portal(client, true, now).toString().contains("public line"));
            assertEquals(403, assertThrows(ApiError.class, () -> store.submit(client, serverSend, false, now)).status);
            assertFalse(store.directory(now).toString().contains("public line"));
            String id = store.submit(client, send, true, now).get("id");
            assertThrows(ApiError.class, () -> store.submit(client, send, true, now));
            portal.addProperty("publicProfile", true);
            portal.addProperty("publicFaction", true);
            var actions = store.sync(batch, now + 5, now + 5).getAsJsonArray("actions");
            assertEquals(id, actions.get(0).getAsJsonObject().get("id").getAsString());
            assertEquals(0, store.sync(batch, now + 6, now + 6).getAsJsonArray("actions").size());
            JsonObject directory = store.directory(now);
            assertEquals(1, directory.getAsJsonArray("players").size());
            assertEquals(1, directory.getAsJsonArray("factions").size());
            assertFalse(directory.toString().contains(player));
            assertFalse(directory.toString().contains("private"));
            assertFalse(directory.toString().contains("public line"));
            assertEquals(0, store.directory(now + enabled.staleMillis + 10).getAsJsonArray("players").size());
            JsonObject denied = Json.GSON.toJsonTree(Map.of("type", "open", "value", "yes", "session", session))
                    .getAsJsonObject();
            assertThrows(ApiError.class, () -> store.submit(client, denied, false, now + 3000));
            send.addProperty("type", "description");
            store.submit(client, send, false, now + 3000);
            store.revoke(client);
            assertEquals(0, store.sync(batch, now + 3001, now + 3001).getAsJsonArray("actions").size());
            assertEquals(0, store.directory(now + 3001).getAsJsonArray("players").size());
        }
    }

    @Test
    void recoveryRotatesPortalBindingAndHidesOldApprovalsBeforeResync() throws Exception {
        var enabled = new GatewayConfig(new Properties(), null, GatewayConfig.randomKey());
        try (GatewayStore store = new GatewayStore(directory.resolve("recover.db"), enabled)) {
            String player = java.util.UUID.randomUUID().toString();
            String ref = "1:20:player-" + player;
            JsonObject batch = batch();
            JsonObject view = Json.GSON.toJsonTree(Map.of("playerId", player, "name", "Ash", "tag", "Ember",
                    "portal", Map.of("chat", true, "publicProfile", true, "publicFaction", false, "role", "LEADER")))
                    .getAsJsonObject();
            batch.getAsJsonObject("snapshots").add(ref, view);
            String link = GatewayConfig.randomKey();
            batch.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of("id", "redeem", "ref", ref, "scope", "player",
                    "hash", GatewayAuth.linkFingerprint(link), "expires", Long.toString(now + 300000))));
            store.sync(batch, now, now);
            String key = store.exchangePlayerCode(link, now).get("token").getAsString();
            String binding = store.sync(batch, now + 1, now + 1).getAsJsonObject("portalBindings").get(ref).getAsString();
            view.addProperty("portalBinding", binding);
            String reset = GatewayConfig.randomKey();
            batch.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of("id", "reset", "ref", ref, "scope", "reset",
                    "hash", GatewayAuth.resetFingerprint(reset), "expires", Long.toString(now + 300000))));
            store.sync(batch, now + 2, now + 2);
            assertEquals(1, store.directory(now + 2).getAsJsonArray("players").size());
            String replacement = store.resetPlayer(reset, GatewayAuth.fingerprint(key), player, now + 3)
                    .get("token").getAsString();
            var client = store.authenticate(GatewayAuth.fingerprint(replacement), now + 3);
            assertFalse(store.portal(client, true, now + 3).has("portal"));
            assertEquals(0, store.directory(now + 3).getAsJsonArray("players").size());
            var next = store.sync(batch, now + 4, now + 4).getAsJsonObject("portalBindings");
            assertFalse(binding.equals(next.get(ref).getAsString()));
            assertFalse(store.portal(client, true, now + 4).has("portal"));
        }
    }

    @Test
    void resetsRequireAFreshCurrentLinkAndOnlyTheLatestUnusedCodeWorks() throws Exception {
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            String player = java.util.UUID.randomUUID().toString();
            String ref = "1:20:player-" + player;
            JsonObject batch = batch();
            batch.add("snapshots", Json.GSON.toJsonTree(Map.of(ref, Map.of("playerId", player))));
            String link = GatewayConfig.randomKey();
            batch.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of("id", "link", "ref", ref, "scope", "player",
                    "hash", GatewayAuth.linkFingerprint(link), "expires", Long.toString(now + 300000))));
            store.sync(batch, now, now);
            String key = store.exchangePlayerCode(link, now).get("token").getAsString();
            String binding = GatewayAuth.fingerprint(key);
            String old = GatewayConfig.randomKey();
            String code = GatewayConfig.randomKey();
            for (String value : new String[]{old, code}) {
                batch.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of(
                        "id", java.util.UUID.randomUUID().toString(), "ref", ref, "scope", "reset",
                        "hash", GatewayAuth.resetFingerprint(value), "expires", Long.toString(now + 300000))));
            }
            store.sync(batch, now + 1, now + 1);
            assertThrows(ApiError.class, () -> store.exchangePlayerCode(code, now));
            assertThrows(ApiError.class, () -> store.resetPlayer(old, binding, player, now));
            assertThrows(ApiError.class, () -> store.resetPlayer(code, hash, player, now));
            assertThrows(ApiError.class, () -> store.resetPlayer(code, binding, "another", now));
            assertEquals(401, assertThrows(ApiError.class,
                    () -> store.resetPlayer(code, binding, player, now + 300000)).status);
            assertEquals(503, assertThrows(ApiError.class,
                    () -> store.resetPlayer(code, binding, player, now + 31000)).status);
            String next = store.resetPlayer(code, binding, player, now + 2).get("token").getAsString();
            assertThrows(ApiError.class, () -> store.authenticate(binding, now + 2));
            store.sync(batch, now + 3, now + 3);
            assertThrows(ApiError.class, () -> store.resetPlayer(code, binding, player, now + 3));
            String third = GatewayConfig.randomKey();
            batch.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of("id", "third", "ref", ref,
                    "scope", "reset", "hash", GatewayAuth.resetFingerprint(third), "expires", Long.toString(now + 300000))));
            store.sync(batch, now + 4, now + 4);
            assertThrows(ApiError.class, () -> store.resetPlayer(third, GatewayAuth.fingerprint(next), player, now + 4));
            String current = store.resetPlayer(third, binding, player, now + 4).get("token").getAsString();
            String pending = GatewayConfig.randomKey();
            batch.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of("id", "pending", "ref", ref,
                    "scope", "reset", "hash", GatewayAuth.resetFingerprint(pending), "expires", Long.toString(now + 300000))));
            store.sync(batch, now + 5, now + 5);
            store.revoke(store.authenticate(GatewayAuth.fingerprint(current), now + 5));
            assertThrows(ApiError.class, () -> store.resetPlayer(pending, binding, player, now + 6));
        }
    }

    private Webhook hook() {
        return Webhook.create(Json.GSON.toJsonTree(Map.of("destination", "audit",
                "events", new String[] {"WALLS_CHECKED"})).getAsJsonObject(), config);
    }

    private void event(JsonObject batch, String id, String type) {
        batch.getAsJsonArray("events").add(Json.GSON.toJsonTree(Map.of("ref", "alpha", "type", type,
                "id", id, "player", "Alice", "time", System.currentTimeMillis() + 1, "detail", "", "tag", "Alpha")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"LEVEL_UP", "QUEST_COMPLETED", "ACHIEVEMENT_UNLOCKED", "PERK_ACTIVATED", "PERKS_RESET",
            "RAID_ENDED", "BASE_BREACHED"})
    void eventsGoOnlyToMatchingSubscriptions(String type) throws Exception {
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            GatewayStore.Client client = pair(store);
            store.add(client, hook());
            Webhook selected = Webhook.create(Json.GSON.toJsonTree(Map.of("destination", "audit",
                    "events", new String[] {type})).getAsJsonObject(), config);
            store.add(client, selected);
            JsonObject events = batch();
            event(events, "award", type);
            store.sync(events, now + 1, now);
            DeliveryWorker.Delivery delivery = store.next(now + 1);
            assertEquals(selected.id(), delivery.hook().id());
            assertEquals(type, delivery.event().get("type").getAsString());
        }
    }

    @Test
    void revocationSurvivesAChangeOfLeaderAndProtectsOtherFoundingDates() throws Exception {
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            String other = GatewayAuth.fingerprint(GatewayConfig.randomKey());
            JsonObject first = batch();
            first.add("snapshots", Json.GSON.toJsonTree(Map.of("1:20:alice", Map.of(), "1:200:bob", Map.of())));
            first.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of(
                    "id", "initial", "ref", "1:20:alice", "scope", "hooks", "hash", hash)));
            first.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of(
                    "id", "other", "ref", "1:200:bob", "scope", "read", "hash", other)));
            store.sync(first, now, now);
            GatewayStore.Client owner = store.authenticate(hash, now);
            store.add(owner, hook());

            // Bob requested revocation while leading, then transferred back before the next sync.
            JsonObject changed = batch();
            changed.getAsJsonObject("snapshots").add("1:20:bob", JsonNull.INSTANCE);
            changed.getAsJsonObject("snapshots").add("1:20:alice", new JsonObject());
            changed.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of(
                    "id", "revoke", "ref", "1:20:bob", "scope", "revoke")));
            store.sync(changed, now + 1, now + 1);
            assertEquals(401, assertThrows(ApiError.class, () -> store.identify(hash, now + 1)).status);
            assertTrue(store.hooks(owner).isEmpty());
            assertEquals("1:200:bob", store.authenticate(other, now + 1).ref());
        }
    }

    @Test
    void recentlySignedOldSnapshotsCannotRefreshAccessOrDeliveries() throws Exception {
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            store.add(pair(store), hook());
            JsonObject delayed = batch();
            delayed.addProperty("capturedAt", now);
            event(delayed, "queued", "WALLS_CHECKED");
            long later = now + config.staleMillis + 1;
            assertEquals(409, assertThrows(ApiError.class, () -> store.sync(delayed, later, later)).status);
            assertEquals(503, assertThrows(ApiError.class, () -> store.authenticate(hash, later)).status);
            assertNull(store.next(later));
            delayed.addProperty("capturedAt", now + 10);
            store.sync(delayed, later, later);
            assertNotNull(store.authenticate(hash, later));
            assertEquals(503, assertThrows(ApiError.class, () -> store.authenticate(hash, later + 10)).status);
            assertEquals(503, assertThrows(ApiError.class, () -> store.top(later + 10)).status);
            assertNull(store.next(later + 10));
        }
    }

    @Test
    void rejectedApprovalsAndEmptyRevocationsDoNotAccumulatePermanentReceipts() throws Exception {
        Path file = directory.resolve("gateway.db");
        try (GatewayStore store = new GatewayStore(file, config)) {
            pair(store);
            for (int i = 1; i <= 4; i++) {
                JsonObject attempts = batch();
                for (int j = 0; j < GatewayAuth.MAX_PENDING_GRANTS; j++) {
                    attempts.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of("id", i + "-" + j,
                            "ref", j % 2 == 0 ? "alpha" : "other", "scope", j % 2 == 0 ? "read" : "revoke",
                            "hash", hash)));
                }
                store.sync(attempts, now + i, now + i);
            }
            assertEquals("hooks", store.authenticate(hash, now + 4).scope());
        }
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + file);
             var sql = db.createStatement();
             var rows = sql.executeQuery("SELECT COUNT(*), (SELECT COUNT(*) FROM recent_grants) FROM grant_receipts")) {
            assertTrue(rows.next());
            assertEquals(1, rows.getInt(1));
            assertEquals(GatewayAuth.MAX_PENDING_GRANTS, rows.getInt(2));
        }
    }

    @Test
    void rejectedGrantStaysRejectedIfARetryArrivesAfterSpaceOpens() throws Exception {
        Properties limits = new Properties();
        limits.setProperty("keys-per-faction", "1");
        Path file = directory.resolve("gateway.db");
        String pending = GatewayAuth.fingerprint(GatewayConfig.randomKey());
        JsonObject request = batch();
        request.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of(
                "id", "at-limit", "ref", "alpha", "scope", "read", "hash", pending)));
        try (GatewayStore store = new GatewayStore(file, new GatewayConfig(limits))) {
            GatewayStore.Client original = pair(store);
            store.sync(request, now + 1, now + 1);
            store.revoke(original);
        }
        try (GatewayStore store = new GatewayStore(file, new GatewayConfig(limits))) {
            store.sync(request, now + 2, now + 2);
            assertEquals(401, assertThrows(ApiError.class, () -> store.identify(pending, now + 2)).status);
            request.getAsJsonArray("grants").get(0).getAsJsonObject().addProperty("id", "fresh-request");
            store.sync(request, now + 3, now + 3);
            assertEquals("read", store.authenticate(pending, now + 3).scope());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"type\":\"UNSUPPORTED\"}", "{"})
    void invalidJobCannotStarveAnUnrelatedReceiver(String body) throws Exception {
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            GatewayStore.Client owner = pair(store);
            store.add(owner, hook());
            store.add(owner, hook());
            JsonObject events = batch();
            event(events, "first", "WALLS_CHECKED");
            store.sync(events, now + 1, now);
            String first = store.next(now).hook().id();
            try (var db = DriverManager.getConnection("jdbc:sqlite:" + directory.resolve("gateway.db"));
                 var corrupt = db.prepareStatement("UPDATE deliveries SET body=? WHERE hook=?")) {
                corrupt.setString(1, body);
                corrupt.setString(2, first);
                assertEquals(1, corrupt.executeUpdate());
            }
            new DeliveryWorker(config, store).run();
            DeliveryWorker.Delivery ready = store.next(now + 1);
            assertNotNull(ready);
            assertFalse(first.equals(ready.hook().id()));
            assertEquals("first", ready.event().get("id").getAsString());
            for (JsonObject hook : store.hooks(owner)) {
                int expected = first.equals(hook.get("id").getAsString()) ? 1 : 0;
                assertEquals(expected, hook.get("failures").getAsInt());
            }
        }
    }

    @Test
    void upgradingTheOriginalDatabasePreservesGrantsAndRetiredRequests() throws Exception {
        Path file = directory.resolve("gateway.db");
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + file); var sql = db.createStatement()) {
            sql.execute("CREATE TABLE seen (id TEXT PRIMARY KEY, stamp INTEGER NOT NULL)");
            sql.execute("INSERT INTO seen VALUES ('retried', 1)");
            sql.execute("CREATE TABLE keys (hash TEXT PRIMARY KEY, ref TEXT, scope TEXT, expires INTEGER)");
            try (var insert = db.prepareStatement("INSERT INTO keys VALUES (?, 'alpha', 'read', ?)")) {
                insert.setString(1, hash);
                insert.setLong(2, now + 60000);
                insert.executeUpdate();
            }
        }
        try (GatewayStore store = new GatewayStore(file, config)) {
            JsonObject retry = batch();
            String retired = GatewayAuth.fingerprint(GatewayConfig.randomKey());
            retry.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of(
                    "id", "retried", "ref", "alpha", "hash", retired, "scope", "hooks")));
            store.sync(retry, now, now);
            assertEquals("read", store.authenticate(hash, now).scope());
            assertEquals(401, assertThrows(ApiError.class, () -> store.authenticate(retired, now)).status);
            store.revoke(store.authenticate(hash, now));
            retry.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of(
                    "id", "reuse", "ref", "alpha", "hash", hash, "scope", "hooks")));
            store.sync(retry, now + 1, now + 1);
            assertThrows(ApiError.class, () -> store.authenticate(hash, now + 1));
        }
    }

    @Test
    void retiredKeyStaysRetiredAfterLostAcknowledgementAndLongOutage() throws Exception {
        Path file = directory.resolve("gateway.db");
        try (GatewayStore store = new GatewayStore(file, config)) {
            store.revoke(pair(store));
        }
        long later = now + 86400001L;
        try (GatewayStore store = new GatewayStore(file, config)) {
            JsonObject retry = batch();
            retry.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of(
                    "id", "approve", "ref", "alpha", "hash", hash, "scope", "hooks")));
            store.sync(retry, later, later);
            assertEquals(401, assertThrows(ApiError.class, () -> store.authenticate(hash, later)).status);
            retry.getAsJsonArray("grants").get(0).getAsJsonObject().addProperty("id", "reuse");
            store.sync(retry, later + 1, later + 1);
            assertEquals(401, assertThrows(ApiError.class, () -> store.authenticate(hash, later + 1)).status);
        }
    }

    @Test
    void aNewSubscriptionCannotReceiveOlderBufferedEvents() throws Exception {
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            GatewayStore.Client owner = pair(store);
            JsonObject backlog = batch();
            event(backlog, "before", "WALLS_CHECKED");
            backlog.getAsJsonArray("events").get(0).getAsJsonObject().addProperty("time", now - 10000);
            store.add(owner, hook());
            event(backlog, "skewed", "WALLS_CHECKED");
            JsonObject skewed = backlog.getAsJsonArray("events").get(1).getAsJsonObject();
            skewed.addProperty("time", now + 20000);
            skewed.addProperty("observedAt", now - 1000);
            store.sync(backlog, now + 1, now + 1);
            assertNull(store.next(now + 1));

            JsonObject fresh = batch();
            event(fresh, "after", "WALLS_CHECKED");
            store.sync(fresh, now + 2, now + 2);
            assertEquals("after", store.next(now + 2).event().get("id").getAsString());
        }
    }

    @Test
    void deduplicatesFiltersAndResumesAfterRestartOnlyWithFreshState() throws Exception {
        Path file = directory.resolve("gateway.db");
        JsonObject events = batch();
        try (GatewayStore store = new GatewayStore(file, config)) {
            GatewayStore.Client client = pair(store);
            Webhook hook = hook();
            store.add(client, hook);
            event(events, "first", "WALLS_CHECKED");
            event(events, "second", "BUFFERS_CHECKED");
            assertFalse(store.hooks(client).toString().contains(config.signingKeys.get("audit")));
            store.sync(events, now + 1, now);
            assertThrows(ApiError.class, () -> store.sync(events, now + 1, now));
            assertThrows(ApiError.class, () -> store.authenticate(hash, now + 31000));
        }
        try (GatewayStore store = new GatewayStore(file, config)) {
            assertThrows(ApiError.class, () -> store.sync(events, now + 1, now));
            assertNull(store.next(now));
            store.sync(events, now + 2, now);
            DeliveryWorker.Delivery job = store.next(now);
            assertEquals("first", job.event().get("id").getAsString());
            assertFalse(job.event().has("ref"));
            store.finish(job, 5000);
            assertNull(store.next(now));
            DeliveryWorker.Delivery retry = store.next(now + 6000);
            assertEquals(1, retry.attempt());
            store.finish(retry, 0);
            assertNull(store.next(now + 6001));
        }
    }

    @Test
    void aStalePageDoesNotBlockReadyDeliveriesForOtherFactions() throws Exception {
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            store.add(pair(store), hook());
            JsonObject alpha = batch();
            event(alpha, "first", "WALLS_CHECKED");
            store.sync(alpha, now + 1, now);

            long later = now + config.staleMillis + 1;
            String betaHash = GatewayAuth.fingerprint(GatewayConfig.randomKey());
            JsonObject beta = batch();
            beta.add("snapshots", Json.GSON.toJsonTree(Map.of("beta", Map.of("tag", "Beta"))));
            beta.getAsJsonArray("grants").add(Json.GSON.toJsonTree(Map.of(
                    "id", "other", "ref", "beta", "hash", betaHash, "scope", "hooks")));
            store.sync(beta, later, later);
            store.add(store.authenticate(betaHash, later), hook());
            event(beta, "second", "WALLS_CHECKED");
            beta.getAsJsonArray("events").get(0).getAsJsonObject().addProperty("ref", "beta");
            store.sync(beta, later + 1, later);
            DeliveryWorker.Delivery ready = store.next(later);
            assertNotNull(ready);
            assertEquals("second", ready.event().get("id").getAsString());
            store.finish(ready, 0);
            assertNull(store.next(later));
            store.sync(alpha, later + 2, later);
            assertEquals("first", store.next(later).event().get("id").getAsString());
        }
    }

    @Test
    void cooldownAndQueueCapacityBoundDeliveryWork() throws Exception {
        Properties limits = new Properties();
        limits.setProperty("target.audit", "https://example.org/events");
        limits.setProperty("hook-queue", "1");
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), new GatewayConfig(limits))) {
            GatewayStore.Client owner = pair(store);
            JsonObject input = Json.GSON.toJsonTree(Map.of("destination", "audit",
                    "events", new String[] {"WALLS_CHECKED"}, "cooldown", 5)).getAsJsonObject();
            store.add(owner, Webhook.create(input, config));
            JsonObject events = batch();
            event(events, "first", "WALLS_CHECKED");
            store.sync(events, now + 1, now);
            DeliveryWorker.Delivery first = store.next(now);
            assertEquals("first", first.event().get("id").getAsString());
            store.finish(first, 0);
            events = batch();
            event(events, "cooldown", "WALLS_CHECKED");
            store.sync(events, now + 2, now + 1000);
            assertNull(store.next(now + 1000));
            events = batch();
            event(events, "allowed", "WALLS_CHECKED");
            store.sync(events, now + 5000, now + 5000);
            events = batch();
            event(events, "overflow", "WALLS_CHECKED");
            store.sync(events, now + 10000, now + 10000);
            DeliveryWorker.Delivery next = store.next(now + 10000);
            assertEquals("allowed", next.event().get("id").getAsString());
            store.finish(next, 0);
            assertNull(store.next(now + 10000));
        }
    }

    @Test
    void lostLeadershipRevokesKeysHooksAndOutstandingNotifications() throws Exception {
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            GatewayStore.Client owner = pair(store);
            store.add(owner, hook());
            JsonObject events = batch();
            event(events, "first", "WALLS_CHECKED");
            store.sync(events, now + 1, now);
            assertEquals("first", store.next(now).event().get("id").getAsString());
            JsonObject changed = batch();
            changed.getAsJsonObject("snapshots").add("alpha", JsonNull.INSTANCE);
            store.sync(changed, now + 2, now);
            assertThrows(ApiError.class, () -> store.authenticate(hash, now));
            assertTrue(store.hooks(owner).isEmpty());
            assertNull(store.next(now));
        }
    }

    @Test
    void deliversSignedDeveloperPayloadAndDoesNotFollowRedirects() throws Exception {
        HttpServer receiver = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        URI url = URI.create("http://127.0.0.1:" + receiver.getAddress().getPort() + "/events");
        // Only this in-process receiver bypasses the HTTPS requirement for operator targets.
        config.targets.put("audit", url);
        Webhook hook = hook();
        AtomicReference<JsonObject> received = new AtomicReference<>();
        receiver.createContext("/events", exchange -> {
            byte[] payload = exchange.getRequestBody().readAllBytes();
            long stamp = Long.parseLong(exchange.getRequestHeaders().getFirst("X-Atlas-Timestamp"));
            String signature = exchange.getRequestHeaders().getFirst("X-Atlas-Signature");
            if (GatewayAuth.matches(GatewayAuth.sign(config.signingKeys.get("audit"), "event", stamp, payload), signature)) {
                received.set(Json.parse(payload));
            }
            exchange.getResponseHeaders().add("Location", url.resolve("/other").toString());
            exchange.sendResponseHeaders(307, -1);
            exchange.close();
        });
        receiver.createContext("/other", exchange -> {
            received.set(null);
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        receiver.start();
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            GatewayStore.Client owner = pair(store);
            store.add(owner, hook);
            JsonObject events = batch();
            event(events, "first", "WALLS_CHECKED");
            store.sync(events, now + 1, now);
            new DeliveryWorker(config, store).run();
            assertEquals("first", received.get().get("id").getAsString());
            assertEquals(GatewayAuth.fingerprint("alpha"), received.get().get("factionId").getAsString());
            assertEquals(hook.id(), received.get().get("subscriptionId").getAsString());
            assertFalse(received.get().has("ref"));
            assertEquals(1, store.hooks(owner).get(0).get("failures").getAsInt());
            assertNull(store.next(now + 10000));
        } finally {
            receiver.stop(0);
        }
    }

    @Test
    void hooksCannotCrossFactionBoundaries() throws Exception {
        try (GatewayStore store = new GatewayStore(directory.resolve("gateway.db"), config)) {
            GatewayStore.Client owner = pair(store);
            Webhook hook = hook();
            store.add(owner, hook);
            GatewayStore.Client other = new GatewayStore.Client("beta", "hooks", "other");
            assertTrue(store.hooks(other).isEmpty());
            assertThrows(ApiError.class, () -> store.remove(other, hook.id()));
            assertEquals(1, store.hooks(owner).size());
            store.revoke(owner);
            assertTrue(store.hooks(owner).isEmpty());
        }
    }
}
