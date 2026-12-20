package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.HeadBuilder;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.util.Times;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;

public class RosterMenu extends Menu {

    private static final String ROSTER_TEXTURE = "https://textures.minecraft.net/texture/"
            + "46ba63344f49dd1c4f5488e926bf3d9e2b29916a6c50d610bb40a5273dc8c82";

    private int page;
    private Faction faction;
    private FPlayer fPlayer;

    public RosterMenu(Player player) {
        super(player, AtlasConfig.getInstance().getMenu().getRosterTitle(), 6, MenuType.FACTION_ROSTER);

        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = this.fPlayer.getFaction();

        page = 1;

        ItemStack PREVIOUS_BUTTON = ItemLibrary.getInstance().create(ItemIcons.PREVIOUS_PAGE);
        ItemStack NEXT_BUTTON = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);
        ItemStack ERROR = ItemLibrary.getInstance().create(ItemIcons.NO_PAGE);

        setItem(47, PREVIOUS_BUTTON, event -> {
            if (page > 0) {
                page--;
                init();
                return;
            }

            setItem(47, ERROR);
            restoreItemLater(47, PREVIOUS_BUTTON);
        });

        setItem(51, NEXT_BUTTON, event -> {
            if (getMaxPages() > 0) {
                page++;
                init();
                return;
            }

            setItem(51, ERROR);
            restoreItemLater(51, NEXT_BUTTON);
        });

        init();
        menuUpdate(this::init);
    }

    public void init() {
        if (!AtlasConfig.getInstance().getFaction().isRosterCommand()) {
            getInventory().clear();
            clearExecutors();
            return;
        }


        Map<String, Long> roster = faction.getRoster();
        MenuPage pages = MathUtility.getPageNumber(roster.size(), page, 45);

        int slotCount = 0;

        for (String playerId : new ArrayList<>(roster.keySet()).subList(pages.getStart(), pages.getEnd())) {

            OfflinePlayer player = Bukkit.getOfflinePlayer(UUID.fromString(playerId));

            try {
                long rosterTime = roster.get(playerId);
                String time = Times.getDurationBreakdown(GameTime.millis() - rosterTime);
                ItemStack head = ItemLibrary.getInstance().create(
                        ItemIcons.ROSTER_PLAYER,
                        HeadBuilder.getInstance().getCustomSkull(ROSTER_TEXTURE),
                                new Refactor("<player>", player.getName()),
                                new Refactor("<time>", time)
                );

                setItem(slotCount, head);
                slotCount++;
            } catch (Exception e) {
//                e.printStackTrace();
            }
        }

        fillEmpty(getFillItem());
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
        return round(this.faction.getRoster().size() / 45);
    }

    private ItemStack getFillItem() {
        return ItemLibrary.getInstance().create(ItemIcons.ROSTER_FILL);
    }
}
