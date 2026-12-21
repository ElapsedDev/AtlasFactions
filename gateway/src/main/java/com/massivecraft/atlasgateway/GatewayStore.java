package com.massivecraft.atlasgateway;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.massivecraft.factions.gateway.GatewayAuth;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.gateway.PortalAction;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/** A single SQLite connection serializes short transactions. No HTTP work runs under this lock. */
final class GatewayStore implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(GatewayStore.class.getName());
    private final Connection db;
    private final GatewayConfig config;
    private final Map<String, Snapshot> snapshots = new HashMap<>();
    private final Map<String, Pending> pending = new HashMap<>();
    private final Map<String, Long> lastAction = new HashMap<>();
    private Snapshot top;
    private Snapshot staff;
    private long lastSync;

    GatewayStore(Path file, GatewayConfig config) throws SQLException, java.io.IOException {
        this.config = config;
        if (Files.notExists(file)) GatewayConfig.privateFile(file);
        db = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
        try (var sql = db.createStatement()) {
            sql.execute("PRAGMA foreign_keys=ON");
            sql.execute("CREATE TABLE IF NOT EXISTS sync (id INTEGER PRIMARY KEY, stamp INTEGER NOT NULL)");
            sql.execute("CREATE TABLE IF NOT EXISTS keys (hash TEXT PRIMARY KEY, ref TEXT NOT NULL,"
                    + " scope TEXT NOT NULL, expires INTEGER NOT NULL)");
            sql.execute("CREATE INDEX IF NOT EXISTS by_faction ON keys(ref)");
            sql.execute("CREATE TABLE IF NOT EXISTS player_resets ("
                    + "owner TEXT PRIMARY KEY REFERENCES keys(hash) ON DELETE CASCADE ON UPDATE CASCADE,"
                    + "binding TEXT NOT NULL, hash TEXT UNIQUE, expires INTEGER NOT NULL)");
            sql.execute("CREATE TABLE IF NOT EXISTS hooks (id TEXT PRIMARY KEY,"
                    + " owner TEXT NOT NULL REFERENCES keys(hash) ON DELETE CASCADE,"
                    + " settings TEXT NOT NULL, last INTEGER DEFAULT 0, failures INTEGER DEFAULT 0)");
            sql.execute("CREATE TABLE IF NOT EXISTS deliveries (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " hook TEXT NOT NULL REFERENCES hooks(id) ON DELETE CASCADE,"
                    + " body TEXT NOT NULL, due INTEGER NOT NULL, attempt INTEGER DEFAULT 0)");
            sql.execute("CREATE INDEX IF NOT EXISTS pending ON deliveries(hook,id)");
            sql.execute("CREATE TABLE IF NOT EXISTS seen (id TEXT PRIMARY KEY, stamp INTEGER NOT NULL)");
            sql.execute("CREATE INDEX IF NOT EXISTS by_time ON seen(stamp)");
            sql.execute("CREATE TABLE IF NOT EXISTS recent_grants (id TEXT PRIMARY KEY)");
            // Earlier builds mixed event and grant IDs. Preserve all existing IDs once, before pruning events.
            if (count("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='grant_receipts'") == 0) {
                db.setAutoCommit(false);
                try {
                    sql.execute("CREATE TABLE grant_receipts (id TEXT PRIMARY KEY, hash TEXT UNIQUE)");
                    sql.execute("INSERT INTO grant_receipts(id) SELECT id FROM seen");
                    sql.execute("INSERT INTO grant_receipts SELECT 'legacy:' || hash, hash FROM keys");
                    db.commit();
                } catch (SQLException failure) {
                    db.rollback();
                    throw failure;
                } finally {
                    db.setAutoCommit(true);
                }
            }
            // Retire credentials from the former in-game staff approval flow on upgrade.
            sql.executeUpdate("DELETE FROM keys WHERE scope IN ('staff','staff_pending')");
            lastSync = count("SELECT COALESCE(MAX(stamp), 0) FROM sync");
        }
    }

    synchronized JsonObject sync(JsonObject batch, long stamp, long now) throws SQLException {
        if (stamp <= lastSync || stamp < now - 30000 || stamp > now + 30000) throw new ApiError(409, "Stale sync");
        // Capture is in gateway time, estimated from the last authenticated reply. Older plugins
        // only supply a signature time. Never give a delayed page a new freshness window on arrival.
        long captured = batch.has("capturedAt") ? batch.get("capturedAt").getAsLong() : Math.min(stamp, now);
        boolean discovery = captured == 0 && batch.getAsJsonObject("snapshots").isEmpty()
                && batch.getAsJsonArray("events").isEmpty() && batch.getAsJsonArray("grants").isEmpty()
                && batch.getAsJsonArray("top").isEmpty();
        if (!discovery && (captured > now || captured < now - config.staleMillis)) {
            throw new ApiError(409, "Stale snapshot");
        }
        ApiError.require(batch.getAsJsonArray("grants").size() <= GatewayAuth.MAX_PENDING_GRANTS);
        Snapshot staffFeed = null;
        if (!discovery && config.staffKey != null && batch.has("staff") && !batch.get("staff").isJsonNull()) {
            JsonObject source = batch.getAsJsonObject("staff");
            JsonObject view = new JsonObject();
            if (source.has("raids")) {
                ApiError.require(source.get("raids").isJsonArray() && source.getAsJsonArray("raids").size() <= 50);
                view.add("raids", source.get("raids"));
            }
            staffFeed = new Snapshot(view, captured);
        }
        Map<String, Snapshot> incoming = new HashMap<>();
        JsonObject result = new JsonObject();
        db.setAutoCommit(false);
        try {
            update("INSERT OR REPLACE INTO sync VALUES (1,?)", stamp);
            update("DELETE FROM keys WHERE expires<=?", now);
            update("UPDATE player_resets SET hash=NULL WHERE hash IS NOT NULL AND expires<=?", now);
            update("DELETE FROM seen WHERE stamp<?", now - 86400000L);
            for (var entry : batch.getAsJsonObject("snapshots").entrySet()) {
                String ref = entry.getKey();
                if (entry.getValue().isJsonNull()) {
                    update("DELETE FROM keys WHERE ref=?", ref);
                } else {
                    incoming.put(ref, new Snapshot(entry.getValue().getAsJsonObject(), captured));
                }
            }
            for (JsonElement item : batch.getAsJsonArray("grants")) {
                grant(item.getAsJsonObject(), incoming, now);
            }
            if (!batch.getAsJsonArray("grants").isEmpty()) {
                update("DELETE FROM recent_grants WHERE rowid <= (SELECT rowid FROM recent_grants"
                        + " ORDER BY rowid DESC LIMIT 1 OFFSET ?)", GatewayAuth.MAX_PENDING_GRANTS);
            }
            boolean overflow = false;
            for (JsonElement item : batch.getAsJsonArray("events")) {
                JsonObject event = item.getAsJsonObject();
                String ref = Json.string(event, "ref", 128);
                if (incoming.containsKey(ref)) overflow |= enqueue(ref, event, now);
            }
            var refs = new HashSet<>(query("SELECT DISTINCT ref FROM keys", row -> row.getString(1)));
            result.add("refs", Json.GSON.toJsonTree(refs));
            result.addProperty("serverTime", now);
            result.addProperty("playerLinks", true);
            result.addProperty("staffFeed", config.staffKey != null);
            // Only redeemed links can request recovery. Older gateways omit this list.
            Map<String, String> active = new HashMap<>();
            for (var entry : query("SELECT ref,hash FROM keys WHERE scope='player'",
                    row -> Map.entry(row.getString(1), row.getString(2)))) {
                active.put(entry.getKey(), entry.getValue());
            }
            result.add("activePlayers", Json.GSON.toJsonTree(active.keySet().stream()
                    .map(ref -> ref.substring(ref.length() - 36)).toList()));
            result.addProperty("portalEnabled", config.portalKey != null);
            if (config.portalKey != null) {
                JsonObject bindings = new JsonObject();
                active.forEach((ref, hash) -> bindings.addProperty(ref, portalBinding(ref, hash)));
                result.add("portalBindings", bindings);
            }
            db.commit();
            if (overflow) LOG.warning("Delivery queue full. Dropped new webhook deliveries.");
            lastSync = stamp;
            snapshots.keySet().retainAll(refs);
            incoming.keySet().retainAll(refs);
            snapshots.putAll(incoming);
            if (config.portalKey != null) result.add("actions", dispatch(active, incoming, now));
            if (!discovery) staff = staffFeed;
            if (!discovery && batch.has("top")) top = new Snapshot(batch.get("top"), captured);
            return result;
        } catch (SQLException | RuntimeException failure) {
            db.rollback();
            throw failure;
        } finally {
            db.setAutoCommit(true);
        }
    }

    private void grant(JsonObject item, Map<String, Snapshot> incoming, long now) throws SQLException {
        String ref = Json.string(item, "ref", 128);
        String scope = Json.string(item, "scope", 16);
        boolean reset = scope.equals("reset");
        boolean player = scope.equals("player") || reset;
        // Discard queued approvals from older plugins without rejecting the rest of the sync.
        if (scope.equals("staff")) return;
        ApiError.require(!ref.startsWith("staff:"));
        ApiError.require(player == GatewayAuth.playerReference(ref));
        // Issued fingerprints stay retired permanently. Other outcomes only need to cover
        // the bridge's single bounded queue, including retries after a lost acknowledgement.
        String id = Json.string(item, "id", 64);
        if (count("SELECT COUNT(*) FROM grant_receipts WHERE id=?", id) > 0
                || update("INSERT OR IGNORE INTO recent_grants(id) VALUES (?)", id) == 0) return;
        if (scope.equals("revoke")) {
            // The issuer may have handed leadership back before this page arrived.
            String prefix = GatewayAuth.factionIdentity(ref) + ":";
            update("DELETE FROM keys WHERE ref=? OR substr(ref,1,?)=?", ref, prefix.length(), prefix);
            return;
        }
        if (!incoming.containsKey(ref)) return;
        ApiError.require(player || scope.equals("read") || scope.equals("hooks"));
        long existing = count("SELECT COUNT(*) FROM keys WHERE ref=?", ref);
        long expires = now + config.lifetime;
        if (player) {
            if (!reset && existing != 0) return;
            String expiry = Json.string(item, "expires", 13);
            ApiError.require(expiry.matches("[0-9]{13}"));
            expires = Math.min(Long.parseLong(expiry), now + 300000);
            if (expires <= now) return;
        }
        if (!reset && (existing >= config.keyLimit
                || (existing == 0 && count("SELECT COUNT(DISTINCT ref) FROM keys") >= 2048))) return;
        String hash = Json.string(item, "hash", 43);
        ApiError.require(hash.matches("[A-Za-z0-9_-]{43}"));
        if (update("INSERT OR IGNORE INTO grant_receipts(id,hash) VALUES (?,?)", id, hash) == 0) return;
        if (reset) {
            // Only an active bearer can own a reset. Revocation cascades and a new code replaces the last.
            update("INSERT INTO player_resets(owner,binding,hash,expires)"
                    + " SELECT hash,hash,?,? FROM keys WHERE ref=? AND scope='player'"
                    + " ON CONFLICT(owner) DO UPDATE SET hash=excluded.hash,expires=excluded.expires", hash, expires, ref);
            return;
        }
        update("INSERT INTO keys VALUES(?,?,?,?)", hash, ref, player ? "pending" : scope, expires);
    }

    synchronized JsonElement staffSnapshot(long now) {
        return fresh(staff, now);
    }

    synchronized JsonObject exchangePlayerCode(String code, long now) throws SQLException {
        String hash = GatewayAuth.linkFingerprint(code);
        List<String> matches = query("SELECT ref FROM keys WHERE hash=? AND scope='pending' AND expires>?",
                row -> row.getString(1), hash, now);
        if (matches.isEmpty()) throw new ApiError(401, "Invalid or expired code");
        String ref = matches.get(0);
        return replacePlayerKey(ref, hash, false, now);
    }

    synchronized JsonObject resetPlayer(String code, String binding, String playerId, long now) throws SQLException {
        List<Client> matches = query("SELECT k.ref,k.scope,k.hash FROM player_resets r JOIN keys k ON k.hash=r.owner"
                        + " WHERE r.hash=? AND r.binding=? AND r.expires>? AND k.expires>? AND k.scope='player'",
                row -> new Client(row.getString(1), row.getString(2), row.getString(3)),
                GatewayAuth.resetFingerprint(code), binding, now, now);
        if (matches.isEmpty() || !matches.get(0).ref.endsWith(":player-" + playerId)) {
            throw new ApiError(401, "Invalid or expired code");
        }
        Client owner = matches.get(0);
        return replacePlayerKey(owner.ref, owner.hash, true, now);
    }

    private JsonObject replacePlayerKey(String ref, String hash, boolean reset, long now) throws SQLException {
        String id = playerSnapshot(ref, now).get("playerId").getAsString();
        String token = "ap_" + GatewayConfig.randomKey();
        String credential = GatewayAuth.fingerprint(token);
        // The code and the bearer are never valid at the same time. Keep both fingerprints retired.
        db.setAutoCommit(false);
        try {
            update("INSERT INTO grant_receipts(id,hash) VALUES (?,?)", "player:" + credential, credential);
            if (reset) {
                // The original fingerprint follows this link across key rotations, including a lost reply.
                // A reset cannot extend the grant. Revoking the link deletes its binding altogether.
                update("UPDATE player_resets SET hash=NULL WHERE owner=?", hash);
                update("UPDATE keys SET hash=? WHERE hash=? AND scope='player'", credential, hash);
            } else if (update("UPDATE keys SET hash=?, scope='player', expires=? WHERE hash=? AND scope='pending'",
                    credential, now + config.lifetime, hash) != 1) {
                throw new ApiError(401, "Code already redeemed");
            }
            db.commit();
        } catch (SQLException | RuntimeException failure) {
            db.rollback();
            throw failure;
        } finally {
            db.setAutoCommit(true);
        }
        JsonObject result = new JsonObject();
        result.addProperty("token", token);
        result.addProperty("playerId", id);
        return result;
    }

    synchronized Client authenticate(String hash, long now) throws SQLException {
        Client client = identify(hash, now);
        fresh(snapshots.get(client.ref), now);
        return client;
    }

    synchronized Client identify(String hash, long now) throws SQLException {
        List<Client> found = query("SELECT ref,scope FROM keys WHERE hash=? AND expires>?",
                row -> new Client(row.getString(1), row.getString(2), hash), hash, now);
        if (found.isEmpty() || found.get(0).scope.endsWith("pending")) throw new ApiError(401, "Invalid or expired key");
        return found.get(0);
    }

    synchronized JsonElement faction(Client client, long now) {
        if (client.scope.equals("player")) return playerSnapshot(client.ref, now);
        return fresh(snapshots.get(client.ref), now);
    }

    private JsonObject playerSnapshot(String ref, long now) {
        JsonObject player = fresh(snapshots.get(ref), now).getAsJsonObject();
        String id = Json.string(player, "playerId", 36);
        ApiError.require(id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
                && ref.endsWith(":player-" + id));
        JsonObject view = new JsonObject();
        for (String key : List.of("playerId", "name", "time", "tag", "members", "points", "totals", "progression")) {
            if (player.has(key)) view.add(key, player.get(key));
        }
        return view;
    }

    // A distinct, non-credential identifier for one redeemed link. Recovery rotates it.
    private static String portalBinding(String ref, String hash) {
        return GatewayAuth.fingerprint("atlas-portal:" + ref + ":" + hash);
    }

    private static JsonObject currentPortal(Snapshot snapshot, String ref, String hash) {
        JsonObject player = snapshot.body.getAsJsonObject();
        JsonElement binding = player.get("portalBinding");
        if (binding == null || !binding.isJsonPrimitive() || !binding.getAsJsonPrimitive().isString()
                || !portalBinding(ref, hash).equals(binding.getAsString())) return null;
        return player.getAsJsonObject("portal");
    }

    synchronized JsonObject portal(Client client, boolean verified, long now) throws SQLException {
        if (!"player".equals(client.scope) || !client.equals(authenticate(client.hash, now))) {
            throw new ApiError(403, "Active player link required");
        }
        JsonObject view = playerSnapshot(client.ref, now);
        JsonObject source = currentPortal(snapshots.get(client.ref), client.ref, client.hash);
        if (source != null) {
            JsonObject details = source.deepCopy();
            boolean chat = verified && enabled(details, "chat");
            if (!chat) details.remove("messages");
            details.addProperty("canChat", chat);
            boolean serverChat = verified && enabled(details, "serverChatAvailable")
                    && enabled(details, "serverChat") && enabled(details, "serverChatAllowed");
            if (!serverChat) details.remove("serverMessages");
            details.addProperty("canServerChat", serverChat);
            view.add("portal", details);
        }
        return view;
    }

    private static boolean enabled(JsonObject details, String key) {
        JsonElement flag = details.get(key);
        return flag != null && flag.isJsonPrimitive() && flag.getAsJsonPrimitive().isBoolean() && flag.getAsBoolean();
    }

    synchronized Map<String, String> submit(Client client, JsonObject input, boolean verified, long now)
            throws SQLException {
        JsonObject details = portal(client, verified, now).getAsJsonObject("portal");
        String type = Json.string(input, "type", 16);
        String value = Json.string(input, "value", 180);
        String session = Json.string(input, "session", 36);
        boolean permission = type.equals("permission");
        String role = permission ? Json.string(input, "role", 16) : "";
        String action = permission ? Json.string(input, "permission", 32) : "";
        ApiError.require(input.size() == (permission ? 5 : 3) && PortalAction.valid(type, value, role, action));
        JsonObject controls = details == null ? null : details.getAsJsonObject("controls");
        String scope = permission ? "permissions" : type;
        boolean authorized = details != null && switch (type) {
            case "chat" -> enabled(details, "canChat");
            case "serverchat" -> enabled(details, "canServerChat");
            default -> enabled(details, "control") && "LEADER".equals(details.get("role").getAsString())
                    && controls != null && enabled(controls, scope);
        };
        if (!authorized || !session.equals(details.get("session").getAsString())) {
            throw new ApiError(403, "Approval required");
        }
        if (lastAction.getOrDefault(client.ref, 0L) > now - 2500 || pending.containsKey(client.ref)) {
            throw new ApiError(429, "Please wait");
        }
        String id = UUID.randomUUID().toString();
        long expires = now + 15000;
        var command = Map.of("ref", client.ref, "id", id, "session", session, "type", type,
                "value", value, "role", role, "permission", action, "expires", Long.toString(expires));
        pending.put(client.ref, new Pending(client.hash, command, expires));
        lastAction.put(client.ref, now);
        return Map.of("id", id);
    }

    // Deliver at most once with a fresh snapshot of the same link and in-game approval.
    private JsonElement dispatch(Map<String, String> active, Map<String, Snapshot> incoming, long now) {
        List<Map<String, String>> actions = new ArrayList<>();
        lastAction.keySet().retainAll(active.keySet());
        pending.entrySet().removeIf(entry -> {
            String ref = entry.getKey();
            Pending item = entry.getValue();
            if (item.expires <= now || !item.owner.equals(active.get(ref))) return true;
            if (!incoming.containsKey(ref) || actions.size() >= 16) return false;
            JsonObject view = currentPortal(incoming.get(ref), ref, item.owner);
            if (view != null && view.has("session") && item.command.get("session").equals(view.get("session").getAsString())) {
                actions.add(item.command);
            }
            return true;
        });
        return Json.GSON.toJsonTree(actions);
    }

    synchronized JsonObject directory(long now) throws SQLException {
        List<JsonObject> players = new ArrayList<>();
        List<JsonObject> factions = new ArrayList<>();
        for (var link : query("SELECT ref,hash FROM keys WHERE scope='player' AND expires>?",
                row -> Map.entry(row.getString(1), row.getString(2)), now)) {
            String ref = link.getKey();
            Snapshot snapshot = snapshots.get(ref);
            if (snapshot == null || snapshot.captured < now - config.staleMillis) continue;
            JsonObject view = snapshot.body.getAsJsonObject();
            JsonObject portal = currentPortal(snapshot, ref, link.getValue());
            if (portal == null) continue;
            if (portal.get("publicProfile").getAsBoolean() && players.size() < 512) {
                JsonObject profile = new JsonObject();
                profile.add("name", view.get("name"));
                profile.add("tag", view.get("tag"));
                profile.add("role", portal.get("role"));
                players.add(profile);
            }
            if (portal.get("publicFaction").getAsBoolean() && "LEADER".equals(portal.get("role").getAsString())
                    && factions.size() < 512) {
                JsonObject faction = new JsonObject();
                for (String key : List.of("tag", "members", "points")) faction.add(key, view.get(key));
                faction.add("description", portal.get("description"));
                faction.add("open", portal.get("open"));
                factions.add(faction);
            }
        }
        return Json.GSON.toJsonTree(Map.of("players", players, "factions", factions)).getAsJsonObject();
    }

    private record Pending(String owner, Map<String, String> command, long expires) {
    }

    synchronized JsonElement feature(Client client, long now, String field) {
        JsonObject snapshot = faction(client, now).getAsJsonObject();
        if (!snapshot.has(field)) throw new ApiError(404, "Feature unavailable");
        return snapshot.get(field);
    }

    synchronized JsonElement top(long now) {
        return fresh(top, now);
    }

    private JsonElement fresh(Snapshot snapshot, long now) {
        if (snapshot == null || snapshot.captured < now - config.staleMillis) throw new ApiError(503, "Sync unavailable");
        return snapshot.body;
    }

    synchronized void revoke(Client client) throws SQLException {
        update("DELETE FROM keys WHERE hash=?", client.hash);
    }

    synchronized List<JsonObject> hooks(Client client) throws SQLException {
        return query("SELECT settings,failures FROM hooks JOIN keys ON owner=hash WHERE ref=?", row -> {
            JsonObject summary = Json.GSON.fromJson(row.getString(1), Webhook.class).summary();
            summary.addProperty("failures", row.getLong(2));
            return summary;
        }, client.ref);
    }

    synchronized void add(Client client, Webhook hook) throws SQLException {
        requireCurrent(client);
        if (hooks(client).size() >= config.hookLimit) throw new ApiError(409, "Hook limit reached");
        JsonObject settings = Json.GSON.toJsonTree(hook).getAsJsonObject();
        settings.addProperty("createdAt", System.currentTimeMillis());
        update("INSERT INTO hooks(id,owner,settings) VALUES (?,?,?)", hook.id(), client.hash, settings.toString());
    }

    private void requireCurrent(Client client) throws SQLException {
        if (!client.equals(authenticate(client.hash, System.currentTimeMillis()))) throw new ApiError(401, "Invalid key");
    }

    synchronized void remove(Client client, String id) throws SQLException {
        requireCurrent(client);
        int rows = update("DELETE FROM hooks WHERE id=? AND owner IN (SELECT hash FROM keys WHERE ref=?)",
                id, client.ref);
        if (rows == 0) throw new ApiError(404, "Unknown hook");
    }

    private boolean enqueue(String ref, JsonObject event, long now) throws SQLException {
        GatewayEvent type = GatewayEvent.valueOf(Json.string(event, "type", 32));
        if (!config.events.contains(type)) return false;
        if (update("INSERT OR IGNORE INTO seen VALUES (?,?)", Json.string(event, "id", 64), now) == 0) return false;
        JsonObject body = event.deepCopy();
        body.remove("ref");
        // Older senders only include gameplay time. Current senders account for clock skew using signed replies.
        JsonElement observed = body.remove("observedAt");
        long occurred = (observed == null ? body.get("time") : observed).getAsLong();
        for (Subscription subscription : query("SELECT settings,last FROM hooks JOIN keys ON owner=hash WHERE ref=?",
                row -> new Subscription(Json.GSON.fromJson(row.getString(1), Webhook.class), row.getLong(2)), ref)) {
            Webhook hook = subscription.hook;
            if (occurred <= hook.createdAt()) continue;
            if (!hook.events().contains(type) || now - subscription.last < hook.cooldown() * 1000L) continue;
            if (count("SELECT COUNT(*) FROM deliveries") >= config.queue) return true;
            update("INSERT INTO deliveries(hook,body,due) VALUES (?,?,?)", hook.id(), body.toString(), now);
            update("UPDATE hooks SET last=? WHERE id=?", now, hook.id());
        }
        return false;
    }

    synchronized DeliveryWorker.Delivery next(long now) throws SQLException {
        if (snapshots.values().stream().noneMatch(snapshot -> snapshot.captured >= now - config.staleMillis)) return null;
        // A reconnect may refresh factions on separate pages. Skip stale subscriptions, preserving their order.
        try (PreparedStatement statement = db.prepareStatement("""
                SELECT d.id,d.attempt,settings,body,k.ref FROM deliveries d JOIN hooks h ON d.hook=h.id
                JOIN keys k ON h.owner=k.hash WHERE due<=? AND expires>?
                AND NOT EXISTS (SELECT 1 FROM deliveries x WHERE x.hook=d.hook AND x.id<d.id)
                ORDER BY d.id
                """)) {
            bind(statement, now, now);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    String ref = rows.getString(5);
                    Snapshot snapshot = snapshots.get(ref);
                    if (snapshot == null || snapshot.captured < now - config.staleMillis) continue;
                    try {
                        return delivery(rows, ref);
                    } catch (JsonParseException | IllegalArgumentException invalid) {
                        discard(rows.getLong(1));
                        return null;
                    }
                }
            }
        }
        return null;
    }

    private DeliveryWorker.Delivery delivery(ResultSet row, String ref) throws SQLException {
        Webhook hook = Json.GSON.fromJson(row.getString(3), Webhook.class);
        JsonObject event = Json.GSON.fromJson(row.getString(4), JsonObject.class);
        if (hook == null || hook.destination() == null || event == null) {
            throw new IllegalArgumentException("Incomplete delivery");
        }
        if (!hook.discord()) {
            // Include a stable identity even for jobs queued by an older version. Keep the leader UUID private.
            event.addProperty("factionId", GatewayAuth.fingerprint(GatewayAuth.factionIdentity(ref)));
            event.addProperty("subscriptionId", hook.id());
        }
        return new DeliveryWorker.Delivery(row.getLong(1), row.getInt(2), hook, event);
    }

    synchronized void finish(DeliveryWorker.Delivery job, long delay) throws SQLException {
        if (delay > 0) {
            update("UPDATE deliveries SET attempt=attempt+1,due=? WHERE id=?", System.currentTimeMillis() + delay, job.id());
        } else if (delay < 0) {
            discard(job.id());
        } else {
            update("DELETE FROM deliveries WHERE id=?", job.id());
        }
    }

    private void discard(long id) throws SQLException {
        update("UPDATE hooks SET failures=failures+1 WHERE id=(SELECT hook FROM deliveries WHERE id=?)", id);
        update("DELETE FROM deliveries WHERE id=?", id);
        LOG.warning("Discarded failed webhook delivery " + id);
    }

    private int update(String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = db.prepareStatement(sql)) {
            bind(statement, values);
            return statement.executeUpdate();
        }
    }

    private long count(String sql, Object... values) throws SQLException {
        return query(sql, row -> row.getLong(1), values).get(0);
    }

    private <T> List<T> query(String sql, Row<T> read, Object... values) throws SQLException {
        try (PreparedStatement statement = db.prepareStatement(sql)) {
            bind(statement, values);
            try (ResultSet rows = statement.executeQuery()) {
                List<T> result = new ArrayList<>();
                while (rows.next()) result.add(read.read(rows));
                return result;
            }
        }
    }

    private void bind(PreparedStatement statement, Object... values) throws SQLException {
        for (int index = 0; index < values.length; index++) statement.setObject(index + 1, values[index]);
    }

    @Override
    public synchronized void close() throws SQLException {
        db.close();
    }

    private interface Row<T> {
        T read(ResultSet row) throws SQLException;
    }

    private record Snapshot(JsonElement body, long captured) {
    }

    private record Subscription(Webhook hook, long last) {
    }

    record Client(String ref, String scope, String hash) {
    }
}
