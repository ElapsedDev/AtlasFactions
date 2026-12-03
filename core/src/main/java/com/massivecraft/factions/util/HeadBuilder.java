package com.massivecraft.factions.util;

import com.cryptomorin.xseries.XMaterial;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.spi.AsyncExecutor;
import lombok.Getter;
import lombok.Value;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HeadBuilder {

    private static final int REQUEST_TIMEOUT_MILLIS = 5_000;
    private static final int MAX_URL_HEADS = 512;
    private static final int MAX_PLAYER_TEXTURES = 4_096;
    private static final long TEXTURE_CACHE_MILLIS = 6L * 60L * 60L * 1_000L;
    private static final long MISSING_CACHE_MILLIS = 60L * 1_000L;

    @Getter
    private static HeadBuilder instance;

    private final TextureLookup textureLookup;
    private final Logger logger;
    private final LongSupplier clock;
    private final Map<String, ItemStack> cachedUrlHeads;
    private final Map<String, TextureEntry> cachedTextures;
    private final ConcurrentHashMap<String, CompletableFuture<String>> pendingLookups;
    private final AtomicBoolean accepting;

    private HeadBuilder() {
        this(
                new MojangTextureLookup(),
                FactionsPlugin.getInstance().getLogger(),
                System::currentTimeMillis
        );
    }

    HeadBuilder(TextureLookup textureLookup, Logger logger, LongSupplier clock) {
        this.textureLookup = textureLookup;
        this.logger = logger;
        this.clock = clock;
        this.cachedUrlHeads = boundedCache(MAX_URL_HEADS);
        this.cachedTextures = boundedCache(MAX_PLAYER_TEXTURES);
        this.pendingLookups = new ConcurrentHashMap<>();
        this.accepting = new AtomicBoolean(true);
    }

    public static void initialize() {
        instance = new HeadBuilder();
    }

    public static void shutdown() {
        HeadBuilder current = instance;
        instance = null;

        if (current != null) current.close();
    }

    public ItemStack getCustomSkull(String textureUrl) {
        String url = trim(textureUrl);
        if (url == null) return newHead();

        synchronized (cachedUrlHeads) {
            ItemStack cached = cachedUrlHeads.get(url);
            if (cached != null) return cached.clone();
        }

        ItemStack head = createHead(textureValue(url));
        synchronized (cachedUrlHeads) {
            ItemStack cached = cachedUrlHeads.get(url);
            if (cached != null) return cached.clone();

            cachedUrlHeads.put(url, head.clone());
            return head;
        }
    }

    public ItemStack getPlayerSkull(String name) {
        return getCustomPlayerSkull(name);
    }

    public ItemStack getCustomPlayerSkull(String playerName) {
        String key = playerKey(playerName);
        if (key == null || !Platform.get().supportsPlayerHeadTextures()) return newHead();

        TextureEntry cached = getTexture(key);
        if (cached != null) {
            return cached.getTexture() == null ? newHead() : createHead(cached.getTexture());
        }

        requestPlayerTexture(playerName);
        return newHead();
    }

    public String getPlayerValue(String playerName) {
        String key = playerKey(playerName);
        if (key == null) return null;

        TextureEntry cached = getTexture(key);
        if (cached != null) return cached.getTexture();

        requestPlayerTexture(playerName);
        return null;
    }

    public void cache(Player player) {
        if (player == null || !accepting.get() || !Platform.get().supportsPlayerHeadTextures()) {
            return;
        }

        try {
            String texture = trim(Platform.get().getPlayerTexture(player));
            if (texture == null) return;

            putTexture(playerKey(player.getName()), texture, TEXTURE_CACHE_MILLIS);
            putTexture("uuid:" + player.getUniqueId().toString(), texture, TEXTURE_CACHE_MILLIS);
        } catch (RuntimeException exception) {
            logger.log(Level.FINE, "Could not cache the joined player's skin texture.", exception);
        }
    }

    public void cacheOnlinePlayers() {
        if (!Platform.get().supportsPlayerHeadTextures()) return;

        FactionsPlugin plugin = FactionsPlugin.getInstance();

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            plugin.getTaskScheduler().runForEntity(
                    "player-head-cache",
                    player,
                    () -> cache(player)
            );
        }
    }

    public CompletableFuture<ItemStack> getPlayerSkullAsync(String name) {
        String key = playerKey(name);
        if (key == null || !Platform.get().supportsPlayerHeadTextures()) {
            return CompletableFuture.completedFuture(newHead());
        }

        TextureEntry cached = getTexture(key);
        if (cached != null) {
            return CompletableFuture.completedFuture(
                    cached.getTexture() == null ? newHead() : createHead(cached.getTexture())
            );
        }

        ItemStack fallback = newHead();
        CompletableFuture<ItemStack> result = new CompletableFuture<>();
        requestPlayerTexture(name).whenComplete((texture, failure) -> {
            if (failure != null || texture == null || !accepting.get()) {
                result.complete(fallback);
                return;
            }

            try {
                FactionsPlugin.getInstance().getTaskScheduler().runGlobal(
                        "player-head-build",
                        () -> result.complete(createHead(texture))
                );
            } catch (RuntimeException schedulingFailure) {
                result.complete(fallback);
            }
        });
        return result;
    }

    CompletableFuture<String> requestPlayerTexture(String playerName) {
        String key = playerKey(playerName);
        if (key == null || !accepting.get()) return CompletableFuture.completedFuture(null);

        TextureEntry cached = getTexture(key);
        if (cached != null) return CompletableFuture.completedFuture(cached.getTexture());

        CompletableFuture<String> request = new CompletableFuture<>();
        CompletableFuture<String> pending = pendingLookups.putIfAbsent(key, request);
        if (pending != null) return pending;

        try {
            AsyncExecutor.supplyIo("player-head-lookup", () -> findTexture(playerName))
                    .whenComplete((profile, failure) -> completeLookup(key, request, profile));
        } catch (RuntimeException exception) {
            completeLookup(key, request, null);
        }

        return request;
    }

    int getPendingLookupCount() {
        return pendingLookups.size();
    }

    private ProfileTexture findTexture(String playerName) {
        try {
            return textureLookup.find(playerName);
        } catch (Exception exception) {
            logger.log(Level.FINE, "Could not retrieve a player skin texture from Mojang.", exception);
            return null;
        }
    }

    private void completeLookup(String key, CompletableFuture<String> request,
                                ProfileTexture profile) {
        if (accepting.get()) {
            if (profile == null || trim(profile.getTexture()) == null) {
                putMissing(key);
            } else {
                putTexture(key, profile.getTexture(), TEXTURE_CACHE_MILLIS);

                String uuid = trim(profile.getUuid());
                if (uuid != null) {
                    putTexture("uuid:" + uuid, profile.getTexture(), TEXTURE_CACHE_MILLIS);
                }
            }
        }

        pendingLookups.remove(key, request);
        request.complete(profile == null ? null : profile.getTexture());
    }

    private void putMissing(String key) {
        synchronized (cachedTextures) {
            TextureEntry current = getTexture(key);
            if (current != null && current.getTexture() != null) return;
            putTexture(key, null, MISSING_CACHE_MILLIS);
        }
    }

    private void putTexture(String key, String texture, long lifetime) {
        if (key == null || !accepting.get()) return;

        TextureEntry entry = new TextureEntry(
                texture,
                clock.getAsLong() + lifetime
        );
        cachedTextures.put(key, entry);
    }

    private TextureEntry getTexture(String key) {
        synchronized (cachedTextures) {
            TextureEntry entry = cachedTextures.get(key);
            if (entry == null) return null;
            if (entry.getExpiresAt() > clock.getAsLong()) return entry;

            cachedTextures.remove(key);
            return null;
        }
    }

    private ItemStack createHead(String texture) {
        ItemStack head = newHead();
        if (texture == null) return head;

        try {
            Platform.get().applyPlayerHeadTexture(head, texture);
        } catch (RuntimeException exception) {
            logger.log(Level.FINE, "Could not apply a player-head texture.", exception);
        }

        return head;
    }

    private ItemStack newHead() {
        return XMaterial.PLAYER_HEAD.parseItem();
    }

    private String textureValue(String textureUrl) {
        JsonObject skin = new JsonObject();
        skin.addProperty("url", textureUrl);

        JsonObject textures = new JsonObject();
        textures.add("SKIN", skin);

        JsonObject root = new JsonObject();
        root.add("textures", textures);
        return Base64.getEncoder().encodeToString(
                root.toString().getBytes(StandardCharsets.UTF_8)
        );
    }

    private String playerKey(String playerName) {
        String name = trim(playerName);
        return name == null ? null : "name:" + name.toLowerCase(Locale.ROOT);
    }

    private String trim(String value) {
        if (value == null) return null;

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    void close() {
        if (!accepting.compareAndSet(true, false)) return;

        for (CompletableFuture<String> request : pendingLookups.values()) {
            request.cancel(false);
        }

        pendingLookups.clear();
        cachedTextures.clear();
        cachedUrlHeads.clear();
    }

    private static <K, V> Map<K, V> boundedCache(int maximumSize) {
        return Collections.synchronizedMap(new LinkedHashMap<K, V>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > maximumSize;
            }
        });
    }

    interface TextureLookup {

        ProfileTexture find(String playerName) throws Exception;
    }

    @Value
    static class ProfileTexture {

        String uuid;
        String texture;
    }

    @Value
    private static class TextureEntry {

        String texture;
        long expiresAt;
    }

    private static final class MojangTextureLookup implements TextureLookup {

        @Override
        public ProfileTexture find(String playerName) throws Exception {
            String uuid = findUuid(playerName);
            if (uuid == null) return null;

            URL url = new URL("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid);
            try (InputStreamReader reader = openReader(url)) {
                JsonObject profile = new JsonParser().parse(reader).getAsJsonObject();
                JsonArray properties = profile.getAsJsonArray("properties");
                if (properties == null) return null;

                for (JsonElement element : properties) {
                    JsonObject property = element.getAsJsonObject();
                    if (!property.has("name") || !property.has("value")) continue;
                    if (!"textures".equals(property.get("name").getAsString())) continue;

                    return new ProfileTexture(uuid, property.get("value").getAsString());
                }
            }

            return null;
        }

        private String findUuid(String playerName) throws Exception {
            URL url = new URL("https://api.mojang.com/users/profiles/minecraft/" + playerName);
            try (InputStreamReader reader = openReader(url)) {
                JsonObject profile = new JsonParser().parse(reader).getAsJsonObject();
                return profile.has("id") ? profile.get("id").getAsString() : null;
            }
        }

        private static InputStreamReader openReader(URL url) throws Exception {
            URLConnection connection = url.openConnection();
            connection.setConnectTimeout(REQUEST_TIMEOUT_MILLIS);
            connection.setReadTimeout(REQUEST_TIMEOUT_MILLIS);
            return new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8);
        }
    }
}
