package com.massivecraft.factions.config.settings;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.adapter.ConfigAdapter;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

final class ChestBlacklist {

    private static final Pattern RULE = Pattern.compile("[A-Z][A-Z0-9_]*(:[0-9]{1,3})?");

    private final Set<Material> materials = EnumSet.noneOf(Material.class);
    private final Set<XMaterial> legacyVariants = EnumSet.noneOf(XMaterial.class);

    boolean isEmpty() {
        return materials.isEmpty() && legacyVariants.isEmpty();
    }

    boolean matches(ItemStack item) {
        if (item == null) return false;
        if (materials.contains(item.getType())) return true;
        for (XMaterial variant : legacyVariants) {
            if (variant.isSimilar(item)) return true;
        }
        return false;
    }

    private boolean add(String value) {
        if (!RULE.matcher(value).matches()) return false;
        int separator = value.indexOf(':');
        String name = separator < 0 ? value : value.substring(0, separator);
        int data = separator < 0 ? 0 : Integer.parseInt(value.substring(separator + 1));
        XMaterial variant = XMaterial.matchXMaterial(value).orElse(null);
        if (data != 0 && (variant == null || variant.getData() != data)) {
            variant = legacyVariant(name, data);
        }

        if (variant != null && variant.get() != null) {
            if (XMaterial.supports(1, 13)) materials.add(variant.get());
            else legacyVariants.add(variant);
            return true;
        }

        // Paper may know a new item before XSeries does. Never drop nonzero data or default to stone.
        if (data != 0) return false;
        Material material = Material.getMaterial(name);
        if (material == null) return false;
        materials.add(material);
        return true;
    }

    private static XMaterial legacyVariant(String name, int data) {
        // On flattened servers XSeries prefers an exact modern name (STONE) over its old variant (STONE:1).
        for (XMaterial candidate : XMaterial.VALUES) {
            if (candidate.getData() != data) continue;
            for (String alias : candidate.getLegacy()) {
                if (name.equals(alias)) return candidate;
            }
        }
        return null;
    }

    public static final class Adapter implements ConfigAdapter {

        @Override
        public Object read(FactionsPlugin plugin, FileConfiguration config, Field field,
                           String path, Object defaultValue) {
            if (!config.isList(path)) throw new IllegalArgumentException("Expected a list of chest materials");
            ChestBlacklist blacklist = new ChestBlacklist();
            List<?> entries = config.getList(path, Collections.emptyList());
            for (int index = 0; index < entries.size(); index++) {
                Object entry = entries.get(index);
                String value = entry instanceof String ? ((String) entry).trim().toUpperCase(Locale.ROOT) : "";
                if (!blacklist.add(value)) {
                    plugin.getLogger().warning("Ignoring unknown chest material at " + path + "[" + index + "]");
                }
            }
            return blacklist;
        }
    }
}
