package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class FactionShop extends Menu {

    Player player;
    FPlayer fPlayer;
    Faction faction;

    public FactionShop(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getShopTitle(),
                AtlasConfig.getInstance().getMenu().getShopRows(),
                MenuType.FACTION_SHOP
        );

        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = fPlayer.getFaction();

        init();

        menuUpdate(this::init);
    }

    public void init() {

        for (MenuEntry.Shop item : AtlasConfig.getInstance().getMenu().getShopItems()) {
            setItem(item.getSlot(), ItemLibrary.getInstance().create(item), event -> {
                int cost = item.getCost();

                if (faction.getPoints() < cost) {
                    TL.COMMAND_SHOP_NOTENOUGH.send(player);
                    return;
                }


                TL.COMMAND_SHOP_PURCHASE.send(player);
                faction.subtractPoints(cost);

                for (String command : item.getCommands()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("<player>", player.getName()));
                }
            });
        }

    }
}
