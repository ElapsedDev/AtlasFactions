package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class FactionChestMenu extends Menu {

    private Faction faction;

    public FactionChestMenu(Player player, Faction faction) {
        super(player, AtlasConfig.getInstance().getFaction().getChestTitle().replace("<faction>", faction.getTag()), faction.getChestInventory().getSize() / 9, MenuType.FACTION_CHEST);

        this.faction = faction;

        init();

        menuUpdate(this::init);
    }

    public void init() {

        Inventory inventory = faction.getChestInventory();

        for (int i = 0; i < faction.getChestInventory().getSize(); i++) {
            setItem(i, inventory.getItem(i));
        }
    }

}
