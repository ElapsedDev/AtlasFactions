package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.structure.FactionStrikeInfo;
import com.massivecraft.factions.util.*;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.UUID;

public class StrikeMenu extends Menu {

    Player player;
    FPlayer fPlayer;
    Faction faction;
    int page = 0;

    public StrikeMenu(Player player, Faction faction) {
        super(player, AtlasConfig.getInstance().getMenu().getStrikeTitle(), 6, MenuType.STRIKES);

        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = faction;

        init();
        menuUpdate(this::init);

        ItemStack PREVIOUS_BUTTON = ItemLibrary.getInstance().create(ItemIcons.PREVIOUS_PAGE);
        ItemStack NEXT_BUTTON = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);
        ItemStack ERROR = ItemLibrary.getInstance().create(ItemIcons.NO_PAGE);

        setItem(47, PREVIOUS_BUTTON, event -> {
            if (page > 0) {
                page--;
                return;
            }

            setItem(47, ERROR);
            restoreItemLater(47, PREVIOUS_BUTTON);
        });


        setItem(51, NEXT_BUTTON, event -> {
            if (getMaxPages() > 0) {
                page++;
                return;
            }

            setItem(51, ERROR);
            restoreItemLater(51, NEXT_BUTTON);
        });
    }

    public void init() {
        if (!AtlasConfig.getInstance().getFaction().isStrikesCommand()) {
            getInventory().clear();
            clearExecutors();
            return;
        }


        MenuPage pages = MathUtility.getPageNumber(faction.getStrikes().size(), page, 45);

        int slotCount = 0;

        for (FactionStrikeInfo strike : new ArrayList<>(faction.getStrikes()).subList(pages.getStart(), pages.getEnd())) {

            ItemStack showCaseItem = ItemLibrary.getInstance().create(
                    ItemIcons.STRIKE_INFORMATION,
                            new Refactor("<reason>", strike.getReason()),
                            new Refactor("<punisher>", Bukkit.getOfflinePlayer(UUID.fromString(strike.getOfficer())).getName()),
                            new Refactor("<faction>", strike.getFaction()),
                            new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - strike.getTime()))
            );

            int tempCount = slotCount;

            setItem(slotCount, showCaseItem, event -> {

                if (!AtlasConfig.getInstance().getFaction().isStrikesCommand()) return;
                if (fPlayer.isAdminBypassing() || player.isOp()) {

                    faction.getStrikes().remove(strike);
                    removeItem(tempCount);
                    setItem(tempCount, getFillItem());
                    clearExecutors();
                    init();
                }

            });

            slotCount++;
        }

        fillEmptyBypass(getFillItem());
    }

    private ItemStack getFillItem() {
        return ItemLibrary.getInstance().create(ItemIcons.STRIKE_FILL);
    }

    private int round(double d) { // 0.6
        int i = (int) d; // 0
        double result = d - (double) i; // 0.6
        if (result > 0.0 && result < 0.5) { // 0.6
            return d < 0 ? -(i + 1) : i + 1;
        } else {
            return d < 0 ? -i : i;
        }
    }

    private int getMaxPages() {
        return round(faction.getStrikes().size() / 45);
    }
}
