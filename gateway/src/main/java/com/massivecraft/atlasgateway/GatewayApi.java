package com.massivecraft.atlasgateway;

import com.google.gson.JsonObject;
import com.massivecraft.factions.gateway.GatewayAuth;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

final class GatewayApi implements HttpHandler {

    private static final Logger LOG = Logger.getLogger(GatewayApi.class.getName());
    private final GatewayConfig config;
    private final GatewayStore store;
    private final String key;
    private final Budget peers = new Budget();
    private final Budget anonymous = new Budget();
    private final Budget clients = new Budget();
    private final Budget failedAuth = new Budget();
    private final Budget syncPeers = new Budget();

    GatewayApi(GatewayConfig config, GatewayStore store, String key) {
        if (key.equals(config.portalKey)) throw new IllegalArgumentException("Use a separate portal key");
        if (key.equals(config.staffKey)) throw new IllegalArgumentException("Use a separate staff service key");
        this.config = config;
        this.store = store;
        this.key = key;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
            try {
                ApiError.require(exchange.getRequestURI().getRawQuery() == null);
                String path = exchange.getRequestURI().getRawPath();
                String peer = exchange.getRemoteAddress().getAddress().getHostAddress();
                long now = System.currentTimeMillis();
                if (path.equals("/internal/v1/sync")) {
                    syncPeers.charge(peer, now, config.syncRate);
                    sync(exchange);
                } else {
                    peers.charge(peer, now, config.peerRate);
                    route(exchange, path, peer, now);
                }
            } catch (ApiError error) {
                if (error.status == 429 && "/internal/v1/sync".equals(exchange.getRequestURI().getRawPath())) {
                    exchange.getResponseHeaders().set("Retry-After", Long.toString(syncPeers.retrySeconds()));
                }
                reply(exchange, error.status, Map.of("error", error.getMessage()));
            } catch (SQLException | RuntimeException error) {
                LOG.warning("Request failed (" + error.getClass().getSimpleName() + ")");
                reply(exchange, 500, Map.of("error", "Service unavailable"));
            }
        }
    }

    private void route(HttpExchange exchange, String path, String remote, long now) throws IOException, SQLException {
        String method = exchange.getRequestMethod();
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (path.startsWith("/v1/staff/")) {
            if (config.staffKey == null || auth != null || !GatewayAuth.matches(config.staffKey,
                    exchange.getRequestHeaders().getFirst("X-Atlas-Staff"))) {
                failedAuth.charge(remote, now, config.rate);
                throw new ApiError(403, "Staff service required");
            }
            if (method.equals("GET") && path.equals("/v1/staff/raids")) {
                reply(exchange, 200, store.staffSnapshot(now));
                return;
            }
            throw new ApiError(404, "Unknown route");
        }
        String service = exchange.getRequestHeaders().getFirst("X-Atlas-Portal");
        boolean portal = config.portalKey != null && GatewayAuth.matches(config.portalKey, service);
        if (service != null && !portal) throw new ApiError(403, "Portal service required");
        if (method.equals("GET") && path.equals("/v1/directory") && portal && auth == null) {
            anonymous.charge(remote, now, config.rate);
            reply(exchange, 200, store.directory(now));
            return;
        }
        if (method.equals("POST") && path.equals("/v1/player/reset")) {
            anonymous.charge(remote, now, config.rate);
            JsonObject input = Json.parse(body(exchange, 192));
            String code = Json.string(input, "code", 16);
            String binding = Json.string(input, "binding", 43);
            String playerId = Json.string(input, "playerId", 36);
            ApiError.require(input.size() == 3 && code.matches("[A-HJ-NP-Z2-9]{16}")
                    && binding.matches("[a-zA-Z0-9_-]{43}") && playerId.length() == 36);
            reply(exchange, 201, store.resetPlayer(code, binding, playerId, now));
            return;
        }
        if (method.equals("POST") && path.equals("/v1/player/link")) {
            anonymous.charge(remote, now, config.rate);
            JsonObject input = Json.parse(body(exchange, 128));
            String code = Json.string(input, "code", 16);
            ApiError.require(input.size() == 1 && code.matches("[A-HJ-NP-Z2-9]{16}"));
            reply(exchange, 201, store.exchangePlayerCode(code, now));
            return;
        }
        if (method.equals("POST") && path.equals("/v1/keys")) {
            anonymous.charge(remote, now, config.rate);
            String token = "af_" + GatewayConfig.randomKey();
            reply(exchange, 201, Map.of("token", token, "fingerprint", GatewayAuth.fingerprint(token)));
            return;
        }
        if (method.equals("GET") && path.equals("/v1/top") && config.publicTop) {
            anonymous.charge(remote, now, config.rate);
            reply(exchange, 200, store.top(now));
            return;
        }
        if (auth == null || !auth.matches("Bearer a[fp]_[a-zA-Z0-9_-]{43}")) {
            anonymous.charge(remote, now, config.rate);
            throw new ApiError(401, "Bearer key required");
        }
        String hash = GatewayAuth.fingerprint(auth.substring(7));
        // Do not allocate a client bucket for arbitrary unverified bearer strings.
        if (!clients.check(hash, now, config.rate)) failedAuth.check(remote, now, config.rate);
        boolean retiring = method.equals("DELETE") && path.equals("/v1/key");
        GatewayStore.Client client;
        try {
            client = retiring ? store.identify(hash, now) : store.authenticate(hash, now);
        } catch (ApiError error) {
            if (error.status == 401) failedAuth.charge(remote, now, config.rate);
            else clients.charge(hash, now, config.rate);
            throw error;
        }
        clients.charge(hash, now, config.rate);
        boolean player = client.scope().equals("player");
        if (player != auth.startsWith("Bearer ap_")) throw new ApiError(403, "Wrong key type");
        if (player && !retiring) {
            boolean chat = portal && "1".equals(exchange.getRequestHeaders().getFirst("X-Atlas-Chat"));
            if (portal && method.equals("POST") && path.equals("/v1/player/action")) {
                reply(exchange, 202, store.submit(client, Json.parse(body(exchange, 2048)), chat, now));
                return;
            }
            if (!method.equals("GET") || !path.equals("/v1/player")) throw new ApiError(403, "Player scope only");
            reply(exchange, 200, portal ? store.portal(client, chat, now) : store.faction(client, now));
        } else if (method.equals("GET") && path.equals("/v1/player")) {
            throw new ApiError(403, "Player key required");
        } else if (method.equals("GET") && path.equals("/v1/faction")) {
            reply(exchange, 200, store.faction(client, now));
        } else if (method.equals("GET") && path.equals("/v1/top")) {
            reply(exchange, 200, store.top(now));
        } else if (method.equals("GET") && path.equals("/v1/tasks")) {
            reply(exchange, 200, store.feature(client, now, "tasks"));
        } else if (method.equals("GET") && path.equals("/v1/attendance")) {
            reply(exchange, 200, store.feature(client, now, "attendance"));
        } else if (method.equals("GET") && path.equals("/v1/recruitment")) {
            reply(exchange, 200, store.feature(client, now, "recruitment"));
        } else if (method.equals("GET") && path.equals("/v1/applications")) {
            reply(exchange, 200, store.feature(client, now, "applications"));
        } else if (method.equals("GET") && path.equals("/v1/raids")) {
            reply(exchange, 200, store.feature(client, now, "raids"));
        } else if (method.equals("GET") && path.equals("/v1/raids/history")) {
            reply(exchange, 200, store.feature(client, now, "raidHistory"));
        } else if (method.equals("GET") && path.equals("/v1/top/history")) {
            reply(exchange, 200, store.feature(client, now, "topHistory"));
        } else if (retiring) {
            store.revoke(client);
            reply(exchange, 200, Map.of("revoked", true));
        } else if (path.startsWith("/v1/hooks")) {
            if (!client.scope().equals("hooks")) throw new ApiError(403, "Hooks scope required");
            if (method.equals("GET") && path.equals("/v1/hooks")) {
                reply(exchange, 200, store.hooks(client));
            } else if (method.equals("POST") && path.equals("/v1/hooks")) {
                Webhook hook = Webhook.create(Json.parse(body(exchange, 4096)), config);
                store.add(client, hook);
                reply(exchange, 201, hook.summary());
            } else if (method.equals("DELETE") && path.matches("/v1/hooks/[a-f0-9-]{36}")) {
                store.remove(client, path.substring("/v1/hooks/".length()));
                reply(exchange, 200, Map.of("deleted", true));
            } else throw new ApiError(404, "Unknown route");
        } else throw new ApiError(404, "Unknown route");
    }

    private static final class Budget {
        private final Map<String, Integer> requests = new HashMap<>();
        private long resetAt;

        synchronized boolean check(String id, long now, int limit) {
            if (now >= resetAt) {
                requests.clear();
                resetAt = now + 60000;
            }
            Integer used = requests.get(id);
            if (used == null ? requests.size() >= 10000 : used >= limit) {
                throw new ApiError(429, "Rate limit exceeded");
            }
            return used != null;
        }

        synchronized void charge(String id, long now, int limit) {
            check(id, now, limit);
            requests.merge(id, 1, Integer::sum);
        }

        synchronized long retrySeconds() {
            return Math.max(1, (resetAt - System.currentTimeMillis() + 999) / 1000);
        }
    }

    private void sync(HttpExchange exchange) throws IOException, SQLException {
        String timestamp = exchange.getRequestHeaders().getFirst("X-Atlas-Timestamp");
        String signature = exchange.getRequestHeaders().getFirst("X-Atlas-Signature");
        if (!exchange.getRequestMethod().equals("POST") || timestamp == null || !timestamp.matches("[0-9]{13}")
                || signature == null || signature.length() != 43) {
            throw new ApiError(401, "Sync credentials required");
        }
        long stamp = Long.parseLong(timestamp);
        byte[] payload = body(exchange, 4194304);
        if (!GatewayAuth.matches(GatewayAuth.sign(key, "sync", stamp, payload), signature)) {
            throw new ApiError(401, "Invalid sync credentials");
        }
        JsonObject response = store.sync(Json.parse(payload), stamp, System.currentTimeMillis());
        byte[] bytes = Json.bytes(response);
        exchange.getResponseHeaders().set("X-Atlas-Signature", GatewayAuth.sign(key, "reply", stamp, bytes));
        send(exchange, 200, bytes);
    }

    private byte[] body(HttpExchange exchange, int limit) throws IOException {
        String content = exchange.getRequestHeaders().getFirst("Content-Type");
        if (content == null || !"application/json".equalsIgnoreCase(content.split(";", 2)[0].trim())) {
            throw new ApiError(415, "Expected application/json");
        }
        byte[] bytes = exchange.getRequestBody().readNBytes(limit + 1);
        if (bytes.length > limit) throw new ApiError(413, "Request too large");
        return bytes;
    }

    private void reply(HttpExchange exchange, int status, Object value) throws IOException {
        send(exchange, status, Json.bytes(value));
    }

    private void send(HttpExchange exchange, int status, byte[] bytes) throws IOException {
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
