package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class RaidClaimGridMenu extends Menu {

    private Player player;
    private FPlayer fPlayer;

    private int page;
    private List<FLocation> coords = new ArrayList<>();

    public RaidClaimGridMenu(Player player) {
        super(player, "Raid Claim Grid", 6, MenuType.RAID_CLAIMS_GRID);


        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(this.player);

        this.page = 1;

        ItemStack PREVIOUS_BUTTON = ItemLibrary.getInstance().create(ItemIcons.PREVIOUS_PAGE);
        ItemStack NEXT_BUTTON = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);
        ItemStack ERROR = ItemLibrary.getInstance().create(ItemIcons.NO_PAGE);

        setItem(47, PREVIOUS_BUTTON, event -> {
            if (page > 0) {
                this.page--;
                init();
                return;
            }

            setItem(47, ERROR);
            restoreItemLater(47, PREVIOUS_BUTTON);
        });

        setItem(51, NEXT_BUTTON, event -> {
            if (getMaxPages() > 0) {
                this.page++;
                init();
                return;
            }

            setItem(51, ERROR);
            restoreItemLater(51, NEXT_BUTTON);
        });

        this.coords.addAll(Board.getInstance().getRaidClaims(this.fPlayer.getFaction()));

        init();
        menuUpdate(this::init);
    }

    public void init() {

        MenuPage pages = MathUtility.getPageNumber(this.coords.size(), this.page, 45);

        int slotCount = 0;

        for (FLocation coords : this.coords.subList(pages.getStart(), pages.getEnd())) {

            ItemStack itemStack = ItemLibrary.getInstance().create(
                    ItemIcons.RAID_CLAIM_SHOWCASE,
                            new Refactor("<x>", coords.getX()),
                            new Refactor("<z>", coords.getZ()),
                            new Refactor("<world>", coords.getWorldName())
            );

            setItem(slotCount, itemStack, event -> {});
            slotCount++;
        }

        for (int i = slotCount; i < getInventory().getSize(); i++) {
            setItem(slotCount, new ItemStack(Material.AIR, 1, (byte) 0));
        }

//        fillEmptyBypass(new ItemStack(Material.AIR, 1, (byte) 0));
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
        return round(this.coords.size() / 45);
    }
}
