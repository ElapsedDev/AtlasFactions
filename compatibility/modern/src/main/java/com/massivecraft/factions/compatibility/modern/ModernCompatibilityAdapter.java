package com.massivecraft.factions.compatibility.modern;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class ModernCompatibilityAdapter implements CompatibilityAdapter {

    private final String namespace;
    private final String id;
    private final ServerEnvironment environment;
    private final Map<String, String> capabilities;
    private final Map<String, String> limitations;

    public ModernCompatibilityAdapter(String namespace, ServerEnvironment environment) {
        this.namespace = normalizeKey(namespace);
        this.id = "bukkit-modern";
        this.environment = Objects.requireNonNull(environment, "environment");

        Map<String, String> available = new LinkedHashMap<>();
        available.put("MATERIALS", "modern Bukkit materials");
        available.put("MESSAGES", "Bukkit and Bungee-compatible messages");
        available.put("ITEM_DATA", "PersistentDataContainer");
        available.put("ACTION_BAR", "Spigot action bar");
        available.put("COLORED_PARTICLES", "Bukkit colored dust particles");

        this.capabilities = Collections.unmodifiableMap(available);
        this.limitations = Collections.emptyMap();
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getDistribution() {
        return "Modern";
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
        String lookup = legacyData == 0 ? normalized : normalized + ':' + legacyData;
        Optional<XMaterial> matched = XMaterial.matchXMaterial(lookup);
        Material material = matched.isPresent() ? matched.get().parseMaterial() : null;

        if (material == null) material = Material.matchMaterial(normalized);
        return material == null ? Material.STONE : material;
    }

    @Override
    public ItemStack createItem(String name, int amount, int legacyData) {
        return new ItemStack(resolveMaterial(name, legacyData), Math.max(1, amount));
    }

    @Override
    public List<ItemStack> getBundleItems(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        return meta instanceof BundleMeta ? ((BundleMeta) meta).getItems() : Collections.emptyList();
    }

    @Override
    public void setItemString(ItemStack itemStack, String key, String value) {
        ItemMeta meta = meta(itemStack);
        if (meta == null) return;

        meta.getPersistentDataContainer().set(key(key), PersistentDataType.STRING, value);
        itemStack.setItemMeta(meta);
    }

    @Override
    public void setItemInt(ItemStack itemStack, String key, int value) {
        ItemMeta meta = meta(itemStack);
        if (meta == null) return;

        meta.getPersistentDataContainer().set(key(key), PersistentDataType.INTEGER, value);
        itemStack.setItemMeta(meta);
    }

    @Override
    public void setItemDouble(ItemStack itemStack, String key, double value) {
        ItemMeta meta = meta(itemStack);
        if (meta == null) return;

        meta.getPersistentDataContainer().set(key(key), PersistentDataType.DOUBLE, value);
        itemStack.setItemMeta(meta);
    }

    @Override
    public void setCustomModelData(ItemMeta itemMeta, int value) {
        if (itemMeta != null) itemMeta.setCustomModelData(value);
    }

    @Override
    public boolean hasItemData(ItemStack itemStack, String key) {
        ItemMeta meta = meta(itemStack);
        if (meta == null) return false;

        PersistentDataContainer data = meta.getPersistentDataContainer();
        NamespacedKey namespacedKey = key(key);
        return data.has(namespacedKey, PersistentDataType.STRING)
                || data.has(namespacedKey, PersistentDataType.INTEGER)
                || data.has(namespacedKey, PersistentDataType.DOUBLE);
    }

    @Override
    public void removeItemData(ItemStack itemStack, String key) {
        ItemMeta meta = meta(itemStack);
        if (meta == null) return;

        meta.getPersistentDataContainer().remove(key(key));
        itemStack.setItemMeta(meta);
    }

    @Override
    public int getItemInt(ItemStack itemStack, String key) {
        ItemMeta meta = meta(itemStack);
        if (meta == null) return 0;

        Integer value = meta.getPersistentDataContainer().get(key(key), PersistentDataType.INTEGER);
        return value == null ? 0 : value;
    }

    @Override
    public String getItemString(ItemStack itemStack, String key) {
        ItemMeta meta = meta(itemStack);
        if (meta == null) return null;

        return meta.getPersistentDataContainer().get(key(key), PersistentDataType.STRING);
    }

    @Override
    public double getItemDouble(ItemStack itemStack, String key) {
        ItemMeta meta = meta(itemStack);
        if (meta == null) return 0.0D;

        Double value = meta.getPersistentDataContainer().get(key(key), PersistentDataType.DOUBLE);
        return value == null ? 0.0D : value;
    }

    @Override
    public boolean supportsActionBar() {
        return true;
    }

    @Override
    public void sendActionBar(Player player, String message) {
        if (player == null) return;

        player.spigot().sendMessage(
                ChatMessageType.ACTION_BAR,
                TextComponent.fromLegacyText(message == null ? "" : message)
        );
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
        return world.getMinHeight();
    }

    @Override
    public int getMaxHeight(World world) {
        return world.getMaxHeight();
    }

    @Override
    public Material getBlockType(ChunkSnapshot snapshot, int x, int y, int z) {
        return snapshot.getBlockType(x, y, z);
    }

    @Override
    public boolean supportsColoredDust() {
        return true;
    }

    @Override
    public void sendColoredDust(List<Player> recipients, Location location, int red, int green,
                                int blue, int amount) {
        Particle.DustOptions dust = new Particle.DustOptions(
                Color.fromRGB(component(red), component(green), component(blue)),
                1.0F
        );

        for (Player recipient : recipients) {
            if (recipient == null) continue;
            recipient.spawnParticle(Particle.REDSTONE, location, Math.max(1, amount), dust);
        }
    }

    private ItemMeta meta(ItemStack itemStack) {
        return itemStack == null ? null : itemStack.getItemMeta();
    }

    private NamespacedKey key(String key) {
        return new NamespacedKey(namespace, normalizeKey(key));
    }

    private String normalizeKey(String value) {
        if (value == null) throw new NullPointerException("value");
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
    }

    private String normalizeMaterial(String name) {
        if (name == null || name.trim().isEmpty()) return "STONE";

        String normalized = name.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        int namespaceIndex = normalized.indexOf(':');
        return namespaceIndex < 0 ? normalized : normalized.substring(namespaceIndex + 1);
    }

    private int component(int value) {
        return Math.max(0, Math.min(255, value));
    }

}
