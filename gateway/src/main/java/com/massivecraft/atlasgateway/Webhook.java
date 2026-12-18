package com.massivecraft.atlasgateway;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.massivecraft.factions.gateway.GatewayEvent;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

record Webhook(String id, String destination, Set<GatewayEvent> events, int color, String template,
               String role, int cooldown, long createdAt) {

    private static final String DISCORD = "https://discord.com/api/webhooks/";

    static Webhook create(JsonObject request, GatewayConfig config) {
        String destination = Json.string(request, "destination", 512);
        if (!config.targets.containsKey(destination)) {
            ApiError.require(config.discord && destination.startsWith(DISCORD)
                    && destination.substring(DISCORD.length()).matches("[0-9]{16,22}/[a-zA-Z0-9._-]{40,200}"));
        }
        ApiError.require(request.has("events") && request.get("events").isJsonArray());
        Set<GatewayEvent> events = EnumSet.noneOf(GatewayEvent.class);
        for (JsonElement event : request.getAsJsonArray("events")) {
            ApiError.require(event.isJsonPrimitive() && event.getAsJsonPrimitive().isString());
            try {
                events.add(GatewayEvent.valueOf(event.getAsString()));
            } catch (IllegalArgumentException failure) {
                throw new ApiError(400, "Unknown event");
            }
        }
        ApiError.require(!events.isEmpty() && config.events.containsAll(events));
        String role = request.has("role") ? Json.string(request, "role", 22) : "";
        ApiError.require(role.isEmpty() || (config.mentions && role.matches("[0-9]{16,22}")));
        String template = request.has("template") ? Json.string(request, "template", 256) : "{player} {detail}";
        return new Webhook(UUID.randomUUID().toString(), destination, events,
                Json.number(request, "color", 3588972, 0xffffff), template, role,
                Json.number(request, "cooldown", 0, 86400),
                0);
    }

    boolean discord() {
        return destination.startsWith(DISCORD);
    }

    URI endpoint(GatewayConfig config) {
        if (discord()) return config.discord ? URI.create(destination + "?wait=true") : null;
        return config.targets.get(destination);
    }

    JsonObject summary() {
        JsonObject result = Json.GSON.toJsonTree(this).getAsJsonObject();
        result.remove("createdAt");
        if (discord()) result.addProperty("destination", "discord");
        return result;
    }

    byte[] payload(JsonObject event, boolean mentions) {
        if (!discord()) return Json.bytes(event);
        String title = event.get("type").getAsString().replace('_', ' ');
        String description = template.replace("{player}", event.get("player").getAsString())
                .replace("{detail}", event.get("detail").getAsString())
                .replace("{type}", title).replace("{faction}", event.get("tag").getAsString()).trim();
        if (description.isBlank()) description = title;
        List<String> roles = new ArrayList<>();
        if (mentions && !role.isEmpty()) roles.add(role);
        return Json.bytes(Map.of(
                "content", roles.isEmpty() ? "" : "<@&" + role + ">",
                "allowed_mentions", Map.of("parse", List.of(), "roles", roles),
                "embeds", List.of(Map.of("title", title + " • " + event.get("tag").getAsString(),
                        "description", description.substring(0, Math.min(description.length(), 2000)),
                        "color", color, "timestamp", Instant.ofEpochMilli(event.get("time").getAsLong()).toString()))));
    }
}
