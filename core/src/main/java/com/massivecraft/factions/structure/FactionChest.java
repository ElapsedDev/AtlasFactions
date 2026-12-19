package com.massivecraft.factions.structure;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.message.Refactor;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

@Getter
public final class FactionChest implements InventoryHolder {

    private final Faction faction;
    private final String title;
    private final Inventory inventory;

    public FactionChest(Faction faction, int size, String title) {
        this.faction = faction;
        this.title = title;
        this.inventory = Bukkit.createInventory(this, size, title);
    }

    public static String titleFor(Faction faction) {
        return AdvancedMessage.legacyString(
                AtlasConfig.getInstance().getFaction().getChestTitle(),
                new Refactor("<faction>", faction.getTag())
        );
    }
}
