package com.massivecraft.factions.compatibility;

import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public interface CompatibilityAdapter extends AutoCloseable {

    String getId();

    String getDistribution();

    ServerEnvironment getEnvironment();

    Map<String, String> getCapabilities();

    Map<String, String> getLimitations();

    Material resolveMaterial(String name, int legacyData);

    ItemStack createItem(String name, int amount, int legacyData);

    default List<ItemStack> getBundleItems(ItemStack item) {
        return Collections.emptyList();
    }

    void setItemString(ItemStack itemStack, String key, String value);

    void setItemInt(ItemStack itemStack, String key, int value);

    void setItemDouble(ItemStack itemStack, String key, double value);

    default void setCustomModelData(ItemMeta itemMeta, int value) {}

    boolean hasItemData(ItemStack itemStack, String key);

    void removeItemData(ItemStack itemStack, String key);

    int getItemInt(ItemStack itemStack, String key);

    String getItemString(ItemStack itemStack, String key);

    double getItemDouble(ItemStack itemStack, String key);

    boolean supportsActionBar();

    void sendActionBar(Player player, String message);

    boolean isArmor(ItemStack itemStack);

    int getMinHeight(World world);

    int getMaxHeight(World world);

    Material getBlockType(ChunkSnapshot snapshot, int x, int y, int z);

    boolean supportsColoredDust();

    void sendColoredDust(List<Player> recipients, Location location, int red, int green, int blue,
                         int amount);

    default boolean supportsPlayerHeadTextures() {
        return false;
    }

    default String getPlayerTexture(Player player) {
        return null;
    }

    default boolean applyPlayerHeadTexture(ItemStack itemStack, String texture) {
        return false;
    }

    @Override
    default void close() {}

    interface Nms {

        void setItemString(ItemStack itemStack, String key, String value);

        void setItemInt(ItemStack itemStack, String key, int value);

        void setItemDouble(ItemStack itemStack, String key, double value);

        boolean hasItemData(ItemStack itemStack, String key);

        void removeItemData(ItemStack itemStack, String key);

        int getItemInt(ItemStack itemStack, String key);

        String getItemString(ItemStack itemStack, String key);

        double getItemDouble(ItemStack itemStack, String key);

        default boolean supportsActionBar() {
            return false;
        }

        default void sendActionBar(Player player, String message) {
            throw new UnsupportedOperationException("Legacy action bars are unavailable");
        }

        boolean supportsColoredDust();

        void sendColoredDust(List<Player> recipients, Location location, int red, int green,
                             int blue, int amount);

        String getPlayerTexture(Player player);

        boolean applyPlayerHeadTexture(ItemStack itemStack, String texture);
    }
}
