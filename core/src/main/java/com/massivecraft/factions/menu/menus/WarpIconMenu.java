package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Set;

public class WarpIconMenu extends Menu {

    private int page;
    private FactionWarp warp;

    public WarpIconMenu(Player player, FactionWarp warp) {
        super(player, AtlasConfig.getInstance().getMenu().getWarpIconTitle(), 6, MenuType.WARP_ICON);

        this.warp = warp;

        init();
        menuUpdate(() -> init());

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

        Set<ItemStack> icons = AtlasConfig.getInstance().getFaction().getWarpIcons();

        MenuPage pages = MathUtility.getPageNumber(icons.size(), page, 45);

        int slotCount = 0;
        int count = 0;

        for (ItemStack icon : icons) {

            count++;
            if (pages.getStart() > count || pages.getEnd() < count) continue;

            ItemStack showCaseItem = ItemLibrary.getInstance().create(
                    ItemIcons.WARP_ICON_OPTION,
                    icon,
                    new Refactor("<warp>", warp.getName())
            );

            ItemStack CONFIRM = ItemLibrary.getInstance().create(ItemIcons.WARP_ICON_CONFIRM, icon);

            setItem(slotCount, showCaseItem, event -> {
                new ConfirmMenu(getPlayer(), CONFIRM, () -> {
                    warp.setIcon(icon);
                    new FactionWarpMenu(getPlayer()).displayMenu();
                }).displayMenu();
            });

            slotCount++;
        }

        for (int i = 0; i < 45; i++) {
            if (this.executors.containsKey(i)) continue;

            setItem(i, getFillItem());
        }
    }

    private ItemStack getFillItem() {
        return ItemLibrary.getInstance().create(ItemIcons.WARP_ICON_FILL);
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
        return round(AtlasConfig.getInstance().getFaction().getWarpIcons().size() / 45);
    }

}
