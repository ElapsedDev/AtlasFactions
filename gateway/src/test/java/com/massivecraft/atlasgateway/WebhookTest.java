package com.massivecraft.atlasgateway;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebhookTest {

    private final GatewayConfig config = new GatewayConfig(new Properties());

    private JsonObject request(String destination) {
        return Json.GSON.toJsonTree(Map.of("destination", destination,
                "events", new String[] {"ALERT"})).getAsJsonObject();
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://127.0.0.1", "https://example.org", "https://discord.com.invalid/api/webhooks/",
            "https://discord.com@127.0.0.1", "https://discord.com/api/webhooks/123/../", "file:///etc/hosts"})
    void usersCannotPickArbitraryDestinations(String destination) {
        assertThrows(ApiError.class, () -> Webhook.create(request(destination), config));
    }

    @Test
    void masksCredentialsAndPreventsMassMentions() {
        String url = "https://discord.com/api/webhooks/123456789123456789/" + GatewayConfig.randomKey();
        JsonObject input = request(url);
        input.addProperty("template", "{player} says {detail}");
        Webhook hook = Webhook.create(input, config);
        assertFalse(hook.summary().toString().contains(url));
        JsonObject message = Json.parse(hook.payload(Json.GSON.toJsonTree(Map.of("player", "Alice",
                "detail", "@everyone", "tag", "Test", "type", "ALERT", "time", 1)).getAsJsonObject(), false));
        assertTrue(message.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").isEmpty());
        assertEquals("Alice says @everyone", message.getAsJsonArray("embeds").get(0).getAsJsonObject()
                .get("description").getAsString());
        input.addProperty("role", "123456789123456789");
        assertThrows(ApiError.class, () -> Webhook.create(input, config));
    }

    @Test
    void retriesOnlyTemporaryFailuresAndHonorsRateLimit() {
        assertEquals(0, DeliveryWorker.retryDelay(204, "", 0));
        assertEquals(-1, DeliveryWorker.retryDelay(302, "", 0));
        assertEquals(-1, DeliveryWorker.retryDelay(404, "", 0));
        assertEquals(4200, DeliveryWorker.retryDelay(429, "4.2", 0));
        assertEquals(8000, DeliveryWorker.retryDelay(503, "", 3));
    }
}
