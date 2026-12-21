package com.massivecraft.factions.gateway;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.massivecraft.factions.concurrent.ManagedExecutors;
import com.massivecraft.factions.config.settings.PluginSettings;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

final class GatewayTransport {

    private static final int MAX_REQUEST_BYTES = 4 * 1024 * 1024;
    private final ManagedExecutors executors;
    private final Gson gson = new GsonBuilder().serializeNulls().create();
    private final URL endpoint;
    private final File keyFile;
    private final int timeout;
    private String secret;
    private volatile boolean closed;
    private volatile HttpURLConnection active;
    private long lastStamp;

    GatewayTransport(PluginSettings settings, File dataFolder, ManagedExecutors executors) {
        this.executors = executors;
        endpoint = endpoint(settings.getGatewayUrl());
        keyFile = new File(dataFolder, "gateway.key");
        timeout = settings.getGatewayTimeout();
    }

    static URL endpoint(String base) {
        URI uri = URI.create(base);
        boolean local = "http".equals(uri.getScheme()) && "127.0.0.1".equals(uri.getHost());
        if ((!local && !"https".equals(uri.getScheme())) || uri.getHost() == null || uri.getUserInfo() != null
                || uri.getQuery() != null || uri.getFragment() != null || !uri.getPath().matches("/?")) {
            throw new IllegalArgumentException("Use an HTTPS origin or HTTP on 127.0.0.1");
        }
        try {
            return uri.resolve("/internal/v1/sync").toURL();
        } catch (MalformedURLException invalid) {
            throw new IllegalArgumentException("Invalid gateway URL");
        }
    }

    void close() {
        closed = true;
        HttpURLConnection connection = active;
        if (connection != null) executors.scheduleTimeout(connection::disconnect, 0);
    }

    Reply exchange(GatewayBatch batch) {
        if (closed) return null;
        Reply progress = new Reply();
        try {
            if (secret == null) {
                String value = System.getenv("ATLAS_GATEWAY_KEY");
                if (value == null) value = new String(Files.readAllBytes(keyFile.toPath()), StandardCharsets.UTF_8).trim();
                if (!value.matches("[a-zA-Z0-9_-]{43,128}")) throw new IOException("Invalid key");
                secret = value;
            }
            send(batch, progress);
        } catch (IOException | com.google.gson.JsonParseException failure) {
            secret = null;
            if (progress.refs == null && progress.retryMillis == 0 && !progress.resetClock) return null;
            progress.incomplete = true;
        }
        return progress;
    }

    private void send(GatewayBatch batch, Reply progress) throws IOException {
        if (closed) throw new IOException("Gateway stopped");
        byte[] bytes = gson.toJson(batch).getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= MAX_REQUEST_BYTES) {
            Reply reply = request(bytes, progress);
            // Each signed response contains all linked identities, even on a partial sync.
            progress.refs = reply.refs;
            progress.playerLinks = reply.playerLinks;
            progress.staffFeed = reply.staffFeed;
            progress.activePlayers = reply.activePlayers;
            progress.portalEnabled = reply.portalEnabled;
            progress.portalBindings = reply.portalBindings;
            if (reply.actions != null) {
                if (reply.actions.size() > 16) throw new IOException("Invalid action count");
                progress.actions.addAll(reply.actions);
            }
            progress.serverTime = reply.serverTime;
            progress.receivedAt = reply.receivedAt;
            progress.completed.addAll(batch.snapshots.keySet());
            return;
        }

        List<String> refs = new ArrayList<>(batch.snapshots.keySet());
        if (refs.size() > 1) {
            int middle = refs.size() / 2;
            send(batch.page(refs.subList(0, middle)), progress);
            send(batch.page(refs.subList(middle, refs.size())), progress);
            return;
        }

        // A single exceptionally large roster must not block revocations and alerts.
        if (refs.size() == 1) {
            String ref = refs.get(0);
            Map<String, Object> snapshot = batch.snapshots.get(ref);
            if (snapshot != null && (snapshot.containsKey("contributions") || snapshot.containsKey("description"))) {
                GatewayBatch reduced = batch.page(refs);
                Map<String, Object> base = new HashMap<>(snapshot);
                base.remove(base.containsKey("contributions") ? "contributions" : "description");
                reduced.snapshots.put(ref, base);
                send(reduced, progress);
                progress.reducedSnapshot = true;
                return;
            }
        }
        throw new IOException("Oversized gateway request");
    }

    private Reply request(byte[] bytes, Reply progress) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) endpoint.openConnection();
        connection.setConnectTimeout(timeout);
        connection.setReadTimeout(timeout);
        connection.setInstanceFollowRedirects(false);
        connection.setDoOutput(true);
        connection.setRequestMethod("POST");
        connection.setFixedLengthStreamingMode(bytes.length);
        connection.setRequestProperty("Content-Type", "application/json");
        long stamp = Math.max(System.currentTimeMillis(), lastStamp + 1);
        lastStamp = stamp;
        connection.setRequestProperty("X-Atlas-Timestamp", Long.toString(stamp));
        connection.setRequestProperty("X-Atlas-Signature", GatewayAuth.sign(secret, "sync", stamp, bytes));

        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeout);
        ScheduledFuture<?> abort = executors.scheduleTimeout(connection::disconnect, timeout);
        active = connection;
        try {
            checkDeadline(deadline);
            try (OutputStream stream = connection.getOutputStream()) {
                stream.write(bytes);
            }
            checkDeadline(deadline);
            int status = connection.getResponseCode();
            if (status != 200) {
                if (status == 429) {
                    int seconds = connection.getHeaderFieldInt("Retry-After", 1);
                    progress.retryMillis = Math.max(1, Math.min(60, seconds)) * 1000L;
                }
                if (status == 409) progress.resetClock = true;
                throw new IOException("Rejected sync");
            }
            byte[] response;
            try (InputStream input = connection.getInputStream()) {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    checkDeadline(deadline);
                    if (output.size() + count > 786432) throw new IOException("Invalid response");
                    output.write(buffer, 0, count);
                }
                response = output.toByteArray();
            }
            checkDeadline(deadline);
            if (!GatewayAuth.matches(GatewayAuth.sign(secret, "reply", stamp, response),
                    connection.getHeaderField("X-Atlas-Signature"))) throw new IOException("Invalid response");
            Reply reply = gson.fromJson(new String(response, StandardCharsets.UTF_8), Reply.class);
            if (reply == null || reply.refs == null || reply.refs.size() > 2048) throw new IOException("Invalid refs");
            if (reply.activePlayers != null && reply.activePlayers.size() > reply.refs.size()) {
                throw new IOException("Invalid player count");
            }
            if (reply.portalBindings != null) {
                if (reply.portalBindings.size() > reply.refs.size()) throw new IOException("Invalid portal count");
                for (Map.Entry<String, String> binding : reply.portalBindings.entrySet()) {
                    if (binding.getKey() == null || binding.getKey().length() > 128 || binding.getValue() == null
                            || !binding.getValue().matches("[A-Za-z0-9_-]{43}")) throw new IOException("Invalid portal binding");
                }
            }
            for (String ref : reply.refs) {
                if (ref == null || ref.length() > 128 || ref.indexOf(':') < 1) throw new IOException("Invalid ref");
            }
            reply.receivedAt = System.currentTimeMillis();
            return reply;
        } catch (IOException failure) {
            connection.disconnect();
            throw failure;
        } finally {
            active = null;
            abort.cancel(false);
        }
    }

    private void checkDeadline(long deadline) throws IOException {
        if (closed || System.nanoTime() - deadline >= 0) throw new IOException("Gateway request expired");
    }

    static final class Reply {
        List<String> refs;
        Set<String> activePlayers;
        boolean playerLinks;
        boolean staffFeed;
        boolean portalEnabled;
        Map<String, String> portalBindings;
        List<Map<String, String>> actions = new ArrayList<>();
        long serverTime;
        transient long receivedAt;
        final transient Set<String> completed = new HashSet<>();
        transient long retryMillis;
        transient boolean incomplete;
        transient boolean resetClock;
        transient boolean reducedSnapshot;
    }
}
