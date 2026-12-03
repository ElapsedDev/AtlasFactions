package com.massivecraft.factions.item;

import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.util.HeadBuilder;
import com.massivecraft.factions.util.MaterialResolver;
import com.massivecraft.factions.message.Refactor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;

final class ItemDefinition {

    private final ItemStack template;
    private final boolean titleConfigured;
    private final String title;
    private final boolean loreConfigured;
    private final List<String> lore;
    private final boolean amountConfigured;
    private final int amount;

    private ItemDefinition(ItemStack template, boolean titleConfigured, String title,
                           boolean loreConfigured, List<String> lore,
                           boolean amountConfigured, int amount) {
        this.template = template == null ? null : template.clone();
        this.titleConfigured = titleConfigured;
        this.title = title;
        this.loreConfigured = loreConfigured;
        this.lore = Collections.unmodifiableList(new ArrayList<>(lore));
        this.amountConfigured = amountConfigured;
        this.amount = amount;
    }

    static ItemDefinition load(ConfigurationSection section) {
        String url = section.getString("url", "").trim();
        String material = section.getString("material", "").trim();
        boolean amountConfigured = section.contains("amount");
        int amount = Math.max(1, section.getInt("amount", 1));
        ItemStack template = null;

        if (!url.isEmpty()) {
            template = HeadBuilder.getInstance().getCustomSkull(url);
            if (template != null) template.setAmount(amount);
        } else if (!material.isEmpty()) {
            template = MaterialResolver.createItem(material, amount, section.getInt("data", 0));
        }

        boolean titleConfigured = section.contains("title");
        boolean loreConfigured = section.contains("lore");
        String title = section.getString("title", "");
        List<String> lore = section.getStringList("lore");

        return new ItemDefinition(
                template,
                titleConfigured,
                title,
                loreConfigured,
                lore,
                amountConfigured,
                amount
        );
    }

    static ItemDefinition missing() {
        return new ItemDefinition(null, false, "", false, Collections.<String>emptyList(), false, 1);
    }

    boolean requiresBase() {
        return template == null;
    }

    ItemStack create(ItemStack suppliedBase, Refactor... placeholders) {
        return create(suppliedBase, UnaryOperator.identity(), placeholders);
    }

    ItemStack create(ItemStack suppliedBase, UnaryOperator<String> formatter) {
        return create(suppliedBase, formatter, new Refactor[0]);
    }

    private ItemStack create(ItemStack suppliedBase, UnaryOperator<String> formatter,
                             Refactor... placeholders) {
        ItemStack source = suppliedBase == null ? template : suppliedBase;
        ItemStack item = source == null
                ? MaterialResolver.createItem("BARRIER", 1, 0)
                : source.clone();

        if (amountConfigured) item.setAmount(amount);

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        if (titleConfigured) {
            meta.setDisplayName(AdvancedMessage.legacyString(formatter.apply(title), placeholders));
        }

        if (loreConfigured) {
            List<String> resolvedLore = new ArrayList<>(lore.size());
            for (String line : lore) resolvedLore.add(formatter.apply(line));
            meta.setLore(AdvancedMessage.legacyStringList(resolvedLore, placeholders));
        }

        item.setItemMeta(meta);
        return item;
    }
}
