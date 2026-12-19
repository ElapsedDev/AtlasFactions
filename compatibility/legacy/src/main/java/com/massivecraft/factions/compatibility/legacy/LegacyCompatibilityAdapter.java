package com.massivecraft.factions.compatibility.legacy;

import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.nms.v1_12_R1.NmsAdapter1_12_R1;
import com.massivecraft.factions.nms.v1_16_R3.NmsAdapter1_16_R3;
import com.massivecraft.factions.nms.v1_8_R3.NmsAdapter1_8_R3;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

final class LegacyCompatibilityAdapter implements CompatibilityAdapter {

    private static final Map<String, String> MATERIAL_ALIASES = new HashMap<String, String>();
    private static final Map<String, Integer> COLORS = new HashMap<String, Integer>();

    static {
        MATERIAL_ALIASES.put("GRASS_BLOCK", "GRASS");
        MATERIAL_ALIASES.put("OAK_DOOR", "WOOD_DOOR");
        MATERIAL_ALIASES.put("GOLDEN_AXE", "GOLD_AXE");
        MATERIAL_ALIASES.put("SPAWNER", "MOB_SPAWNER");
        MATERIAL_ALIASES.put("PLAYER_HEAD", "SKULL_ITEM");

        String[] colors = {
                "WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK", "GRAY",
                "LIGHT_GRAY", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK"
        };

        for (int index = 0; index < colors.length; index++) {
            COLORS.put(colors[index], index);
        }
    }

    private final ServerEnvironment environment;
    private final Nms nms;
    private final Map<String, String> capabilities;
    private final Map<String, String> limitations;

    LegacyCompatibilityAdapter(ServerEnvironment environment) {
        this(
                environment,
                createNms(Objects.requireNonNull(environment, "environment").getNmsRevision())
        );
    }

    LegacyCompatibilityAdapter(ServerEnvironment environment, Nms nms) {
        this.environment = Objects.requireNonNull(environment, "environment");
        this.nms = Objects.requireNonNull(nms, "nms");

        Map<String, String> available = new LinkedHashMap<>();
        available.put("MATERIALS", "legacy Bukkit materials and data values");
        available.put("MESSAGES", "legacy Bukkit chat");
        available.put("ITEM_DATA", "direct NMS " + environment.getNmsRevision());
        available.put("COLORED_PARTICLES", "direct NMS particle packets " + environment.getNmsRevision());
        available.put("PLAYER_HEADS", "direct NMS player-head textures " + environment.getNmsRevision());

        Map<String, String> unavailable = new LinkedHashMap<>();
        if (nms.supportsActionBar()) {
            available.put("ACTION_BAR", "direct NMS action bar " + environment.getNmsRevision());
        } else {
            unavailable.put("ACTION_BAR", "no certified Legacy action-bar adapter");
        }

        this.capabilities = Collections.unmodifiableMap(available);
        this.limitations = Collections.unmodifiableMap(unavailable);
    }

    static boolean supportsNms(String revision) {
        return "v1_8_R3".equals(revision)
                || "v1_12_R1".equals(revision)
                || "v1_16_R3".equals(revision);
    }

    private static Nms createNms(String revision) {
        if ("v1_8_R3".equals(revision)) return new NmsAdapter1_8_R3();
        if ("v1_12_R1".equals(revision)) return new NmsAdapter1_12_R1();
        if ("v1_16_R3".equals(revision)) return new NmsAdapter1_16_R3();
        throw new IllegalStateException("No direct NMS adapter exists for " + revision);
    }

    @Override
    public String getId() {
        return "bukkit-legacy-" + environment.getNmsRevision();
    }

    @Override
    public String getDistribution() {
        return "Legacy";
    }

    @Override
    public ServerEnvironment getEnvironment() {
        return environment;
    }

    @Override
    public Map<String, String> getCapabilities() {
        return capabilities;
    }

    @Override
    public Map<String, String> getLimitations() {
        return limitations;
    }

    @Override
    public Material resolveMaterial(String name, int legacyData) {
        String normalized = normalizeMaterial(name);
        String legacyName = legacyName(normalized);
        Material material = Material.matchMaterial(legacyName);
        return material == null ? Material.STONE : material;
    }

    @Override
    @SuppressWarnings("deprecation")
    public ItemStack createItem(String name, int amount, int legacyData) {
        String normalized = normalizeMaterial(name);
        int data = inferredData(normalized, legacyData);
        return new ItemStack(
                resolveMaterial(normalized, data),
                Math.max(1, amount),
                (short) 0,
                (byte) data
        );
    }

    @Override
    public void setItemString(ItemStack itemStack, String key, String value) {
        nms.setItemString(itemStack, key, value);
    }

    @Override
    public void setItemInt(ItemStack itemStack, String key, int value) {
        nms.setItemInt(itemStack, key, value);
    }

    @Override
    public void setItemDouble(ItemStack itemStack, String key, double value) {
        nms.setItemDouble(itemStack, key, value);
    }

    @Override
    public boolean hasItemData(ItemStack itemStack, String key) {
        return nms.hasItemData(itemStack, key);
    }

    @Override
    public void removeItemData(ItemStack itemStack, String key) {
        nms.removeItemData(itemStack, key);
    }

    @Override
    public int getItemInt(ItemStack itemStack, String key) {
        return nms.getItemInt(itemStack, key);
    }

    @Override
    public String getItemString(ItemStack itemStack, String key) {
        return nms.getItemString(itemStack, key);
    }

    @Override
    public double getItemDouble(ItemStack itemStack, String key) {
        return nms.getItemDouble(itemStack, key);
    }

    @Override
    public boolean supportsActionBar() {
        return nms.supportsActionBar();
    }

    @Override
    public void sendActionBar(Player player, String message) {
        nms.sendActionBar(player, message);
    }

    @Override
    public boolean isArmor(ItemStack itemStack) {
        if (itemStack == null) return false;

        String name = itemStack.getType().name();
        return name.endsWith("_HELMET")
                || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS")
                || name.endsWith("_BOOTS");
    }

    @Override
    public int getMinHeight(World world) {
        return 0;
    }

    @Override
    public int getMaxHeight(World world) {
        return world.getMaxHeight();
    }

    @Override
    @SuppressWarnings("deprecation")
    public Material getBlockType(ChunkSnapshot snapshot, int x, int y, int z) {
        Material material = Material.getMaterial(snapshot.getBlockTypeId(x, y, z));
        return material == null ? Material.AIR : material;
    }

    @Override
    public boolean supportsColoredDust() {
        return nms.supportsColoredDust();
    }

    @Override
    public void sendColoredDust(List<Player> recipients, Location location, int red, int green,
                                int blue, int amount) {
        nms.sendColoredDust(recipients, location, red, green, blue, amount);
    }

    @Override
    public boolean supportsPlayerHeadTextures() {
        return true;
    }

    @Override
    public String getPlayerTexture(Player player) {
        return nms.getPlayerTexture(player);
    }

    @Override
    public boolean applyPlayerHeadTexture(ItemStack itemStack, String texture) {
        return nms.applyPlayerHeadTexture(itemStack, texture);
    }

    private String legacyName(String normalized) {
        String alias = MATERIAL_ALIASES.get(normalized);
        if (alias != null) return alias;

        if (normalized.endsWith("_STAINED_GLASS_PANE")) return "STAINED_GLASS_PANE";
        if (normalized.endsWith("_STAINED_GLASS")) return "STAINED_GLASS";
        if (normalized.endsWith("_WOOL")) return "WOOL";
        if (normalized.endsWith("_TERRACOTTA")) return "STAINED_CLAY";
        return normalized;
    }

    private int inferredData(String normalized, int fallback) {
        for (Map.Entry<String, Integer> color : COLORS.entrySet()) {
            if (normalized.startsWith(color.getKey() + "_")) return color.getValue();
        }

        return fallback;
    }

    private String normalizeMaterial(String name) {
        if (name == null || name.trim().isEmpty()) return "STONE";

        String normalized = name.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        int namespaceIndex = normalized.indexOf(':');
        return namespaceIndex < 0 ? normalized : normalized.substring(namespaceIndex + 1);
    }
}
