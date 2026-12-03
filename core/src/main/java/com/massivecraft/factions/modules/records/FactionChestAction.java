package com.massivecraft.factions.modules.records;

import com.massivecraft.factions.util.MaterialResolver;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.Times;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Getter
public class FactionChestAction implements FactionActionRecord {

    private final String UUID, title, material;
    private final List<String> lore;
    private final int data, amount;
    private final boolean status;
    private final long date;


    public FactionChestAction(Player player, boolean status, ItemStack itemStack) {
        this.UUID = player.getUniqueId().toString();
        this.status = status;
        this.date = System.currentTimeMillis();
        this.amount = itemStack.getAmount();

        this.material = itemStack.getType().name();
        this.data = itemStack.getDurability();

        if (itemStack.hasItemMeta()) {
            ItemMeta itemMeta = itemStack.getItemMeta();

            this.title = itemMeta.hasDisplayName() ? "&f" + itemMeta.getDisplayName() : "";
            this.lore = itemMeta.hasLore() ? itemMeta.getLore() : Collections.singletonList("");
        } else {

            this.title = "";
            this.lore = Collections.singletonList("");
        }
    }

    @Override
    public ItemStack getItemLog() {

        FactionAction type = FactionAction.CHEST;
        OfflinePlayer player = Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID));

        ItemStack item = type.createLog(
                MaterialResolver.createItem(material, amount, data),
                new Refactor("<player>", player.getName()),
                new Refactor("<amount>", amount),
                new Refactor("<status>", status ? "&aPlaced" : "&cTaken"),
                new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date)),
                new Refactor("<title>", title)
        );

        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasLore()) return item;

        List<String> expandedLore = new ArrayList<>();
        for (String line : meta.getLore()) {

            if (line.equalsIgnoreCase("<lore>")) {
                expandedLore.addAll(this.lore);
            } else {
                expandedLore.add(line);
            }
        }

        meta.setLore(expandedLore);
        item.setItemMeta(meta);
        return item;
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.CHEST;
    }

}
