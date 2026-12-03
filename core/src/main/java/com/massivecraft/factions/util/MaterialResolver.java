package com.massivecraft.factions.util;

import com.massivecraft.factions.compatibility.Compatibility;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;

public final class MaterialResolver {

    public static Material resolve(String materialString, int data) {
        if (Compatibility.isInstalled()) {
            return Compatibility.get().resolveMaterial(materialString, data);
        }

        if (materialString == null || materialString.trim().isEmpty()) return Material.STONE;

        String s = materialString.trim().toUpperCase(Locale.ROOT);

        // Support "STONE:0" style
        int colon = s.indexOf(':');
        if (colon > 0) {
            s = s.substring(0, colon);
        }

        Material direct = matchMaterial(s);
        return direct == null ? Material.STONE : direct;
    }

    @SuppressWarnings("deprecation")
    public static ItemStack createItem(String materialString, int amount, int data) {
        if (Compatibility.isInstalled()) {
            return Compatibility.get().createItem(materialString, amount, data);
        }

        return new ItemStack(
                resolve(materialString, data),
                Math.max(1, amount),
                (short) 0,
                (byte) data
        );
    }

    public static ItemStack createItem(String materialString, int amount) {
        if (materialString == null) return createItem(null, amount, 0);

        String material = materialString.trim();
        int separator = material.lastIndexOf(':');

        if (separator <= 0) return createItem(material, amount, 0);

        try {
            int data = Byte.parseByte(material.substring(separator + 1));
            return createItem(material.substring(0, separator), amount, data);
        } catch (NumberFormatException ignored) {
            return createItem(material, amount, 0);
        }
    }

    private static Material matchMaterial(String name) {
        try {
            return Material.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
