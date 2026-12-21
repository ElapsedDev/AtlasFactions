package com.massivecraft.atlasgateway;

import com.google.gson.JsonObject;
import com.massivecraft.factions.gateway.GatewayAuth;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GatewayHttpTest {

    @TempDir Path directory;
    private final String secret = GatewayConfig.randomKey();
    private final HttpClient client = HttpClient.newHttpClient();
    private HttpServer server;
    private GatewayStore store;
    private URI base;

    @BeforeEach
    void open() throws Exception {
        Properties properties = new Properties();
        properties.setProperty("sync-requests-per-minute", "5");
        properties.setProperty("requests-per-minute", "4");
        properties.setProperty("target.audit", "https://example.org/events");
        GatewayConfig config = new GatewayConfig(properties);
        store = new GatewayStore(directory.resolve("gateway.db"), config);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", new GatewayApi(config, store, secret));
        server.start();
        base = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void close() throws Exception {
        server.stop(0);
        store.close();
    }

    @Test
    void playerLinksAreSingleUseAndCannotReadFactionOrHookRoutes() throws Exception {
        String uuid = java.util.UUID.randomUUID().toString();
        String ref = "100:123:player-" + uuid;
        String code = "ABCDEFGHJKLMNPQR";
        long now = System.currentTimeMillis();
        var grant = Map.of("id", "player-grant", "ref", ref, "scope", "player",
                "hash", GatewayAuth.linkFingerprint(code), "expires", Long.toString(now + 300000));
        var profile = Map.of("playerId", uuid, "name", "Sam", "contributions", "omitted", "walls", "omitted");
        byte[] batch = Json.bytes(Map.of("grants", List.of(grant), "events", List.of(),
                "snapshots", Map.of(ref, profile)));
        assertEquals(200, send(sync(batch, now, secret)).statusCode());
        var body = HttpRequest.BodyPublishers.ofByteArray(Json.bytes(Map.of("code", code)));
        var link = request("/v1/player/link").header("Content-Type", "application/json").POST(body);
        var response = send(link);
        assertEquals(201, response.statusCode());
        String token = Json.parse(response.body()).get("token").getAsString();
        assertEquals(401, send(link).statusCode());
        JsonObject player = Json.parse(send(authorized("/v1/player", token)).body());
        assertEquals("Sam", player.get("name").getAsString());
        assertFalse(player.has("contributions") || player.has("walls"));
        assertEquals(403, send(authorized("/v1/faction", token)).statusCode());
        assertEquals(403, send(authorized("/v1/hooks", token)).statusCode());
        assertEquals(403, send(authorized("/v1/top", token)).statusCode());
    }

    @Test
    void expiredGameCodeDoesNotBecomeUsableOnDelayedSync() throws Exception {
        String uuid = java.util.UUID.randomUUID().toString();
        String ref = "100:123:player-" + uuid;
        String code = "ABCDEFGHJKLMNPQR";
        long now = System.currentTimeMillis();
        var grant = Map.of("id", "expired", "ref", ref, "scope", "player",
                "hash", GatewayAuth.linkFingerprint(code), "expires", Long.toString(now - 1));
        byte[] batch = Json.bytes(Map.of("grants", List.of(grant), "events", List.of(),
                "snapshots", Map.of(ref, Map.of("playerId", uuid))));
        assertEquals(200, send(sync(batch, now, secret)).statusCode());
        var body = HttpRequest.BodyPublishers.ofByteArray(Json.bytes(Map.of("code", code)));
        assertEquals(401, send(request("/v1/player/link").header("Content-Type", "application/json").POST(body)).statusCode());
    }

    @Test
    void approvesOnlyBySignedSyncAndRejectsReplayOrForgedPayloads() throws Exception {
        JsonObject key = Json.parse(send(request("/v1/keys").POST(HttpRequest.BodyPublishers.noBody())).body());
        String token = key.get("token").getAsString();
        String hash = GatewayAuth.fingerprint(token);
        assertEquals(hash, key.get("fingerprint").getAsString());
        assertEquals(401, send(authorized("/v1/faction", token)).statusCode());
        byte[] body = Json.bytes(Map.of("snapshots", Map.of("alpha", Map.of("tag", "Alpha")),
                "events", new Object[0], "top", new Object[0],
                "grants", new Object[] {Map.of("id", "approve", "ref", "alpha", "scope", "read", "hash", hash)}));
        long stamp = System.currentTimeMillis();
        assertEquals(401, send(sync(body, stamp, GatewayConfig.randomKey())).statusCode());
        assertEquals(409, send(sync(body, stamp - 60000, secret)).statusCode());
        HttpResponse<byte[]> response = send(sync(body, stamp, secret));
        assertEquals(200, response.statusCode());
        assertTrue(GatewayAuth.matches(GatewayAuth.sign(secret, "reply", stamp, response.body()),
                response.headers().firstValue("X-Atlas-Signature").orElse("")));
        assertEquals(409, send(sync(body, stamp, secret)).statusCode());
        assertEquals("Alpha", Json.parse(send(authorized("/v1/faction", token)).body()).get("tag").getAsString());
        assertEquals(403, send(authorized("/v1/hooks", token)).statusCode());
        assertEquals(400, send(authorized("/v1/faction?ref=beta", token)).statusCode());
        assertEquals(200, send(authorized("/v1/key", token).DELETE()).statusCode());
        assertEquals(200, send(sync(body, stamp + 1, secret)).statusCode());
        assertEquals(401, send(authorized("/v1/faction", token)).statusCode());
    }

    @Test
    void competitionViewsRequireAFreshLinkedFactionAndNeverReturnAnotherTeamsData() throws Exception {
        String token = "af_" + GatewayConfig.randomKey();
        byte[] body = Json.bytes(Map.of("snapshots", Map.of(
                "alpha", Map.of("raids", new String[]{"active"}, "raidHistory", new String[]{"past"},
                        "topHistory", Map.of("peak", 120)),
                "beta", Map.of("raids", new String[]{"private"})),
                "events", new Object[0], "grants", new Object[] {Map.of("id", "approval", "ref", "alpha",
                        "scope", "read", "hash", GatewayAuth.fingerprint(token))}));
        long stamp = System.currentTimeMillis();
        assertEquals(200, send(sync(body, stamp, secret)).statusCode());
        assertEquals(401, send(request("/v1/top/history")).statusCode());
        assertEquals("[\"active\"]", new String(send(authorized("/v1/raids", token)).body()));
        assertEquals("[\"past\"]", new String(send(authorized("/v1/raids/history", token)).body()));
        assertEquals(120, Json.parse(send(authorized("/v1/top/history", token)).body()).get("peak").getAsInt());
        byte[] disabled = Json.bytes(Map.of("snapshots", Map.of("alpha", Map.of("tag", "Alpha")),
                "events", new Object[0], "grants", new Object[0]));
        assertEquals(200, send(sync(disabled, stamp + 1, secret)).statusCode());
        assertEquals(404, send(authorized("/v1/raids", token)).statusCode());
    }

    @Test
    void dutyTotalsArePrivateToTheLinkedFactionAndRespectFeatureRemoval() throws Exception {
        String token = "af_" + GatewayConfig.randomKey();
        byte[] body = Json.bytes(Map.of("snapshots", Map.of(
                "alpha", Map.of("tasks", Map.of("open", 3), "attendance", Map.of("attended", 2)),
                "beta", Map.of("tasks", Map.of("open", 9), "attendance", Map.of("attended", 8))),
                "events", new Object[0], "grants", new Object[] {Map.of("id", "approval", "ref", "alpha",
                        "scope", "read", "hash", GatewayAuth.fingerprint(token))}));
        long stamp = System.currentTimeMillis();
        assertEquals(200, send(sync(body, stamp, secret)).statusCode());
        assertEquals(401, send(request("/v1/tasks")).statusCode());
        assertEquals(401, send(request("/v1/attendance")).statusCode());
        assertEquals(3, Json.parse(send(authorized("/v1/tasks", token)).body()).get("open").getAsInt());
        assertEquals(2, Json.parse(send(authorized("/v1/attendance", token)).body()).get("attended").getAsInt());
        byte[] disabled = Json.bytes(Map.of("snapshots", Map.of("alpha", Map.of("tag", "Alpha")),
                "events", new Object[0], "grants", new Object[0]));
        assertEquals(200, send(sync(disabled, stamp + 1, secret)).statusCode());
        assertEquals(404, send(authorized("/v1/tasks", token)).statusCode());
        assertEquals(404, send(authorized("/v1/attendance", token)).statusCode());
    }

    @Test
    void recruitmentViewsAreScopedToTheLinkedFactionAndDisappearWhenDisabled() throws Exception {
        String token = "af_" + GatewayConfig.randomKey();
        byte[] body = Json.bytes(Map.of("snapshots", Map.of(
                "alpha", Map.of("recruitment", Map.of("listed", true), "applications", Map.of("pending", 2)),
                "beta", Map.of("recruitment", Map.of("listed", false), "applications", Map.of("pending", 9))),
                "events", new Object[0], "grants", new Object[] {Map.of("id", "approval", "ref", "alpha",
                        "scope", "read", "hash", GatewayAuth.fingerprint(token))}));
        long stamp = System.currentTimeMillis();
        assertEquals(200, send(sync(body, stamp, secret)).statusCode());
        assertEquals(401, send(request("/v1/recruitment")).statusCode());
        assertEquals(401, send(request("/v1/applications")).statusCode());
        assertTrue(Json.parse(send(authorized("/v1/recruitment", token)).body()).get("listed").getAsBoolean());
        assertEquals(2, Json.parse(send(authorized("/v1/applications", token)).body()).get("pending").getAsInt());
        byte[] disabled = Json.bytes(Map.of("snapshots", Map.of("alpha", Map.of("tag", "Alpha")),
                "events", new Object[0], "grants", new Object[0]));
        assertEquals(200, send(sync(disabled, stamp + 1, secret)).statusCode());
        assertEquals(404, send(authorized("/v1/recruitment", token)).statusCode());
        assertEquals(404, send(authorized("/v1/applications", token)).statusCode());
    }

    @Test
    void keyOwnerCanRetireAKeyWhileSnapshotsAreUnavailable() throws Exception {
        String token = "af_" + GatewayConfig.randomKey();
        long stale = System.currentTimeMillis() - 60000;
        store.sync(Json.parse(Json.bytes(Map.of("snapshots", Map.of("alpha", Map.of("tag", "Alpha")),
                "events", new Object[0], "grants", new Object[] {Map.of("id", "approval", "ref", "alpha",
                        "scope", "hooks", "hash", GatewayAuth.fingerprint(token))}))), stale, stale);
        assertEquals(503, send(authorized("/v1/faction", token)).statusCode());
        assertEquals(503, send(authorized("/v1/hooks", token)).statusCode());
        assertEquals(200, send(authorized("/v1/key", token).DELETE()).statusCode());
        assertEquals(401, send(authorized("/v1/faction", token)).statusCode());
    }

    @Test
    void rejectsExcessBearerTrafficBeforeConsultingStorage() throws Exception {
        for (int i = 0; i < 4; i++) {
            assertEquals(401, send(authorized("/v1/faction", "af_" + GatewayConfig.randomKey())).statusCode());
        }
        store.close();
        assertEquals(429, send(authorized("/v1/faction", "af_" + GatewayConfig.randomKey())).statusCode());
    }

    @Test
    void repeatedAuthenticatedReadsStopAtTheKeyBudget() throws Exception {
        String token = "af_" + GatewayConfig.randomKey();
        byte[] body = Json.bytes(Map.of("snapshots", Map.of("alpha", Map.of("tag", "Alpha")),
                "events", new Object[0], "grants", new Object[] {Map.of("id", "read", "ref", "alpha",
                        "scope", "read", "hash", GatewayAuth.fingerprint(token))}));
        assertEquals(200, send(sync(body, System.currentTimeMillis(), secret)).statusCode());
        for (int i = 0; i < 4; i++) assertEquals(200, send(authorized("/v1/faction", token)).statusCode());
        store.close();
        assertEquals(429, send(authorized("/v1/faction", token)).statusCode());
    }

    @Test
    void syncHasAnIndependentBudgetBeforeBodyProcessing() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertEquals(401, send(request("/internal/v1/sync")).statusCode());
        }
        HttpResponse<byte[]> limited = send(request("/internal/v1/sync"));
        assertEquals(429, limited.statusCode());
        long retry = limited.headers().firstValueAsLong("Retry-After").orElseThrow();
        assertTrue(retry > 0 && retry <= 60);
        assertEquals(201, send(request("/v1/keys").POST(HttpRequest.BodyPublishers.noBody())).statusCode());
    }

    @Test
    void hookKeyCreatesListsAndDeletesSubscriptionsWithoutExposingTheirSecrets() throws Exception {
        String token = "af_" + GatewayConfig.randomKey();
        byte[] body = Json.bytes(Map.of("snapshots", Map.of("alpha", Map.of("tag", "Alpha")),
                "events", new Object[0], "grants", new Object[] {Map.of("id", "approval", "ref", "alpha",
                        "scope", "hooks", "hash", GatewayAuth.fingerprint(token))}));
        assertEquals(200, send(sync(body, System.currentTimeMillis(), secret)).statusCode());
        String path = "/v1/hooks";
        HttpRequest.Builder create = authorized(path, token).header("Content-Type", "application/json");
        byte[] data = Json.bytes(Map.of("destination", "audit", "events", new String[] {"BANK"}));
        HttpResponse<byte[]> response = send(create.POST(HttpRequest.BodyPublishers.ofByteArray(data)));
        assertEquals(201, response.statusCode());
        JsonObject created = Json.parse(response.body());
        String id = created.get("id").getAsString();
        assertFalse(created.has("secret"));
        String listed = new String(send(authorized(path, token)).body(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(listed.contains(id));
        assertFalse(listed.contains("secret"));
        assertFalse(listed.contains("https://"));
        assertEquals(200, send(authorized(path + "/" + id, token).DELETE()).statusCode());
        assertEquals(404, send(authorized(path + "/" + id, token).DELETE()).statusCode());
    }

    @Test
    void limitsAnonymousRequestsAndMarksSecretsUncacheable() throws Exception {
        for (int i = 0; i < 4; i++) {
            var response = send(request("/v1/keys").POST(HttpRequest.BodyPublishers.noBody()));
            assertEquals(201, response.statusCode());
            assertEquals("no-store", response.headers().firstValue("Cache-Control").orElse(""));
            assertFalse(response.headers().firstValue("Access-Control-Allow-Origin").isPresent());
        }
        assertEquals(429, send(request("/v1/keys").POST(HttpRequest.BodyPublishers.noBody())).statusCode());
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(base.resolve(path));
    }

    private HttpRequest.Builder authorized(String path, String token) {
        return request(path).header("Authorization", "Bearer " + token);
    }

    private HttpRequest.Builder sync(byte[] bytes, long stamp, String key) {
        return request("/internal/v1/sync").header("Content-Type", "application/json")
                .header("X-Atlas-Timestamp", Long.toString(stamp))
                .header("X-Atlas-Signature", GatewayAuth.sign(key, "sync", stamp, bytes))
                .POST(HttpRequest.BodyPublishers.ofByteArray(bytes));
    }

    private HttpResponse<byte[]> send(HttpRequest.Builder request) throws Exception {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
    }
}
