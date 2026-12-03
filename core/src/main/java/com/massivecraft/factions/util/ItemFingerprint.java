package com.massivecraft.factions.util;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Creates the stable comparison key used by configured faction-top item values.
 */
public final class ItemFingerprint {

    private ItemFingerprint() {}

    public static String of(ItemStack itemStack) {
        if (itemStack == null) return "";

        StringBuilder fingerprint = new StringBuilder();
        fingerprint.append(itemStack.getType().toString());
        fingerprint.append(':');
        fingerprint.append(itemStack.getType().getMaxDurability());

        if (itemStack.hasItemMeta()) {
            ItemMeta itemMeta = itemStack.getItemMeta();
            if (itemMeta.hasDisplayName()) fingerprint.append(':').append(itemMeta.getDisplayName());
            if (itemMeta.hasLore()) fingerprint.append(':').append(itemMeta.getLore());
        }

        return fingerprint.toString();
    }
}
