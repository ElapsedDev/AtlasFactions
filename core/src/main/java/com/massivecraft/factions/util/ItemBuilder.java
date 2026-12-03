package com.massivecraft.factions.util;

import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.item.ItemKey;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.message.Refactor;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

@Getter
public class ItemBuilder {

    private static final Enchantment GLOW_ENCHANTMENT = resolveGlowEnchantment();

    private ItemStack itemstack;
    private ItemMeta itemMeta;

    private boolean glowing;

    // Legacy fields kept for compatibility with your existing calls,
    // but they won't use pre-1.13 durability/data APIs.
    private short durability; // deprecated usage (kept but not applied)
    private byte data;        // deprecated usage (kept but not applied)

    private String title;
    private List<String> lore;

    private Integer customModelData; // for 1.14+
    private int amount;
    private final Map<Enchantment, Integer> enchantments;
    private Refactor[] placeholders;

    public ItemBuilder() {
        this(new ItemStack(Material.STONE));
    }

    public ItemBuilder(ItemStack itemStack) {
        this.itemstack = (itemStack == null ? new ItemStack(Material.STONE) : itemStack);
        this.itemMeta = this.itemstack.getItemMeta();
        this.amount = this.itemstack.getAmount();

        this.enchantments = new HashMap<>();
        this.lore = new ArrayList<>();

        // Pull existing meta state if present
        if (this.itemMeta != null) {
            if (this.itemMeta.hasLore() && this.itemMeta.getLore() != null) {
                this.lore = new ArrayList<>(this.itemMeta.getLore());
            }
            if (this.itemMeta.hasEnchants()) {
                this.enchantments.putAll(this.itemMeta.getEnchants());
            }
            if (this.itemMeta.hasDisplayName()) {
                this.title = this.itemMeta.getDisplayName();
            }
        }
    }

    public ItemBuilder(Material material) {
        this(new ItemStack(material == null ? Material.STONE : material));
    }

    /**
     * @deprecated Configured items belong to ItemLibrary. This bridge remains for addon
     * compatibility and does not read configuration or maintain a second cache.
     */
    @Deprecated
    public ItemBuilder(String path) {
        this(ItemLibrary.getInstance().create(ItemKey.of(path)));
    }

    /**
     * @deprecated Configuration parsing belongs to ItemLibrary. This bridge remains for addon
     * compatibility and creates a detached one-time item.
     */
    @Deprecated
    public ItemBuilder(ConfigurationSection config) {
        this(config == null
                ? new ItemStack(Material.BARRIER)
                : ItemLibrary.createTransient(config));
    }

    /**
     * @deprecated ItemBuilder no longer owns configured-item cache state.
     */
    @Deprecated
    public static void clearConfigCache() {
        // Compatibility no-op. ItemLibrary publishes the configured-item cache.
    }

    public ItemBuilder setModelId(int modelId) {
        this.customModelData = modelId;
        return this;
    }


    public ItemBuilder placeholders(Refactor... placeholders) {
        this.placeholders = placeholders;
        return this;
    }

    public ItemBuilder setItemStack(ItemStack itemstack) {
        this.itemstack = (itemstack == null ? new ItemStack(Material.STONE) : itemstack);
        this.itemMeta = this.itemstack.getItemMeta();
        return this;
    }

    public ItemBuilder setMaterial(Material material) {
        this.itemstack = new ItemStack(material == null ? Material.STONE : material);
        this.itemMeta = this.itemstack.getItemMeta();
        return this;
    }

    public ItemBuilder setMaterial(String material) {
        if (material == null) return setMaterial(Material.STONE);
        try {
            return setMaterial(Material.valueOf(material.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return setMaterial(Material.STONE);
        }
    }

    public ItemBuilder setItemMeta(ItemMeta itemMeta) {
        this.itemMeta = itemMeta;
        return this;
    }

    public ItemBuilder setGlowing(boolean glowing) {
        this.glowing = glowing;
        return this;
    }

    /** Legacy; kept for old calls. Prefer PDC/custom model data instead on 1.21. */
    public ItemBuilder setDurability(int durability) {
        this.durability = (short) durability;
        return this;
    }

    public ItemBuilder setTitle(String title, Refactor... placeHolders) {
        this.title = AdvancedMessage.legacyString(title, placeHolders);
        return this;
    }

    public ItemBuilder setTitle(String title) {
        this.title = title;
        return this;
    }

    public ItemBuilder setLore(List<String> lore, Refactor... placeHolders) {
        this.lore = AdvancedMessage.legacyStringList(lore, placeHolders);
        return this;
    }

    public ItemBuilder setLore(List<String> lore) {
        this.lore = (lore == null ? new ArrayList<>() : new ArrayList<>(lore));
        return this;
    }

    public ItemBuilder clearLore() {
        lore.clear();
        return this;
    }

    /** Legacy; kept for old calls. On 1.21 this won't affect modern items. */
    public ItemBuilder setData(int data) {
        this.data = (byte) data;
        return this;
    }

    public ItemBuilder setAmount(int amount) {
        this.amount = amount;
        return this;
    }

    public ItemBuilder addEnchantment(Enchantment enchantment, int level) {
        if (enchantment != null) enchantments.put(enchantment, level);
        return this;
    }

    public ItemBuilder addEnchantment(Enchantment enchantment) {
        return addEnchantment(enchantment, 1);
    }

    public ItemBuilder clearEnchantments() {
        enchantments.clear();
        return this;
    }

    public ItemStack build() {
        // Always build on a clone so this builder can be reused safely
        ItemStack itemStack = (this.itemstack == null ? new ItemStack(Material.STONE) : this.itemstack.clone());

        ItemMeta meta = itemStack.getItemMeta();
        if (meta == null) {
            // Some items can have null meta; return as-is after applying amount
            if (this.amount > 0) itemStack.setAmount(this.amount);
            return itemStack;
        }

        // Apply normal enchants
        for (Map.Entry<Enchantment, Integer> e : enchantments.entrySet()) {
            itemStack.addUnsafeEnchantment(e.getKey(), e.getValue());
        }

        // Glow toggle
        if (glowing) {
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            if (GLOW_ENCHANTMENT != null) itemStack.addUnsafeEnchantment(GLOW_ENCHANTMENT, 1);
        } else {
            meta.removeItemFlags(ItemFlag.HIDE_ENCHANTS);
            if (GLOW_ENCHANTMENT != null) itemStack.removeEnchantment(GLOW_ENCHANTMENT);
        }

        // Amount
        if (this.amount > 0) itemStack.setAmount(this.amount);

        // Title
        if (this.title != null && !this.title.trim().isEmpty()) {
            String title = AdvancedMessage.legacyString(this.title, placeholders);
            meta.setDisplayName(title);
        }

        // Lore
        if (this.lore != null && !this.lore.isEmpty()) {
            meta.setLore(AdvancedMessage.legacyStringList(this.lore, placeholders));
        }

        if (this.customModelData != null) {
            setCustomModelData(meta, this.customModelData);
        }

        // NOTE:
        // durability/data are intentionally NOT applied using legacy APIs (1.21-safe).
        // Use PDC or CustomModelData if you need identifiers.

        itemStack.setItemMeta(meta);
        return itemStack;
    }

    private void setCustomModelData(ItemMeta meta, Integer value) {
        Compatibility.get().setCustomModelData(meta, value);
    }

    @SuppressWarnings("deprecation")
    private static Enchantment resolveGlowEnchantment() {
        Enchantment enchantment = Enchantment.getByName("UNBREAKING");
        return enchantment == null ? Enchantment.getByName("DURABILITY") : enchantment;
    }
}
