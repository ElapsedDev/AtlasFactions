package com.massivecraft.atlasgateway;

import com.google.gson.JsonObject;
import com.massivecraft.factions.gateway.GatewayAuth;
import com.massivecraft.factions.gateway.GatewayEvent;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.util.logging.Logger;

final class DeliveryWorker implements Runnable {

    private static final Logger LOG = Logger.getLogger(DeliveryWorker.class.getName());

    private final GatewayConfig config;
    private final GatewayStore store;
    private final HttpClient client;

    DeliveryWorker(GatewayConfig config, GatewayStore store) {
        this.config = config;
        this.store = store;
        client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(config.timeout))
                .followRedirects(HttpClient.Redirect.NEVER).build();
    }

    @Override
    public void run() {
        try {
            Delivery delivery = store.next(System.currentTimeMillis());
            if (delivery == null) return;
            long delay;
            try {
                delay = send(delivery);
            } catch (IOException failure) {
                delay = backoff(delivery.attempt);
            } catch (RuntimeException invalidJob) {
                // An invalid stored event or target must not monopolize the single worker.
                delay = -1;
            }
            if (delay > 0 && delivery.attempt + 1 >= config.attempts) delay = -1;
            store.finish(delivery, delay);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (SQLException | RuntimeException failure) {
            LOG.warning("Webhook worker failed (" + failure.getClass().getSimpleName() + ")");
        }
    }

    private long send(Delivery job) throws IOException, InterruptedException {
        Webhook hook = job.hook;
        URI uri = hook.endpoint(config);
        if (uri == null || !config.events.contains(GatewayEvent.valueOf(job.event.get("type").getAsString()))) return -1;
        byte[] body = hook.payload(job.event, config.mentions);
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).timeout(Duration.ofMillis(config.timeout))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofByteArray(body));
        if (!hook.discord()) {
            long now = System.currentTimeMillis();
            request.header("X-Atlas-Timestamp", Long.toString(now))
                    .header("X-Atlas-Signature", GatewayAuth.sign(config.signingKeys.get(hook.destination()), "event", now, body));
        }
        // Status and headers are sufficient. Never wait for a receiver to finish streaming a response body.
        HttpResponse<InputStream> result = client.send(request.build(), HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream ignored = result.body()) {
            return retryDelay(result.statusCode(), result.headers().firstValue("Retry-After").orElse(""), job.attempt);
        }
    }

    static long retryDelay(int status, String after, int attempt) {
        if (status >= 200 && status < 300) return 0;
        if (status == 429 || status >= 500 || status == 408) {
            if (after.matches("[0-9]{1,6}([.][0-9]{1,6})?")) {
                return Math.max(backoff(attempt), (long) Math.ceil(Double.parseDouble(after) * 1000));
            }
            return backoff(attempt);
        }
        return -1;
    }

    private static long backoff(int attempt) {
        return 1000L << Math.min(9, attempt);
    }

    record Delivery(long id, int attempt, Webhook hook, JsonObject event) {
    }
}
