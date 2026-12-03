package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class ConfirmMenu extends Menu {

    private Runnable runnable;
    private ItemStack itemStack;

    public ConfirmMenu(Player player, ItemStack stack, Runnable runnable) {
        super(player, AtlasConfig.getInstance().getMenu().getConfirmTitle(), 1, MenuType.CONFIRM_DENY);

        this.itemStack = stack;
        this.runnable = runnable;

        init();

        menuUpdate(() -> init());
    }

    public void init() {
        ItemStack CONFIRM = ItemLibrary.getInstance().create(ItemIcons.CONFIRM);
        ItemStack DENY = ItemLibrary.getInstance().create(ItemIcons.DENY);

        for (int i = 0; i <= 3; i++) {
            setItem(i, CONFIRM, event -> {
                runnable.run();
            });
        }

        setItem(4, itemStack);

        for (int i = 5; i <= 8; i++) {
            setItem(i, DENY, event -> {
                getPlayer().closeInventory();
            });
        }
    }

}
