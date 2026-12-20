package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class CornerPanelMenu extends Menu {

    private Player player;

    public CornerPanelMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getCornerTitle(),
                AtlasConfig.getInstance().getMenu().getCornerRows(),
                MenuType.CORNER
        );

        this.player = player;

        init();
        menuUpdate(this::init);
    }

    public void init() {
        MenuSettings settings = AtlasConfig.getInstance().getMenu();

        for (MenuEntry.CornerPanel panel : settings.getCornerPanels()) {
            ItemStack itemStack = ItemLibrary.getInstance().create(panel);

            setItem(panel.getSlot(), itemStack, event -> {
                if (AtlasConfig.getInstance().getFaction().isCornersCommand()) {
                    new CornerMenu(this.player, panel.getId()).displayMenu();
                }
            });
        }

        fillEmpty(ItemLibrary.getInstance().create(ItemIcons.CORNER_FILL));

    }

}
