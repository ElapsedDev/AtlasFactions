package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.util.HeadBuilder;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.message.Refactor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class AltMenu extends Menu {

    private int page;

    private Player player;
    private FPlayer fPlayer;
    private Faction faction;
    private final ItemLibrary itemLibrary;

    public AltMenu(Player player) {
        super(player, AtlasConfig.getInstance().getMenu().getAltTitle(), 6, MenuType.FACTION_ALTS);

        this.page = 0;

        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = this.fPlayer.getFaction();
        this.itemLibrary = ItemLibrary.getInstance();

        init();

        menuUpdate(this::init);

        ItemStack PREVIOUS_BUTTON = itemLibrary.create(ItemIcons.PREVIOUS_PAGE);
        ItemStack NEXT_BUTTON = itemLibrary.create(ItemIcons.NEXT_PAGE);
        ItemStack ERROR = itemLibrary.create(ItemIcons.NO_PAGE);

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
    }

    public void init() {

        MenuPage pages = MathUtility.getPageNumber(faction.getAltPlayers().size(), page, 45);

        int slotCount = 0;
        int count = 0;

        for (FPlayer alt : this.faction.getAltPlayers()) {

            count++;

            if (pages.getStart() > count || pages.getEnd() < count) continue;

            Refactor playerPlaceholder = new Refactor("<player>", alt.getName());
            ItemStack head = itemLibrary.create(
                    ItemIcons.ALT_MENU_PLAYER,
                    HeadBuilder.getInstance().getCustomPlayerSkull(alt.getName()),
                    playerPlaceholder
            );
            ItemStack TELEPORT = itemLibrary.create(
                    ItemIcons.ALT_MENU_TELEPORT_CONFIRM,
                    head,
                    playerPlaceholder
            );
            ItemStack KICK = itemLibrary.create(
                    ItemIcons.ALT_MENU_KICK_CONFIRM,
                    head,
                    playerPlaceholder
            );

            setItem(slotCount, head, event -> {

                switch (event.getClick()) {
                    case MIDDLE:
                        break;
                    case RIGHT:
                        new ConfirmMenu(player, KICK, () -> {
                           alt.leave();
                           new AltMenu(player).displayMenu();
                        }).displayMenu();
                        break;
                    case LEFT:

//                        if (!alt.isOnline() || alt.getPlayer() == null) return;

                        new ConfirmMenu(player, TELEPORT, () -> {
                                alt.getPlayer().teleport(player.getLocation());
                            new AltMenu(player).displayMenu();
                        }).displayMenu();
                        break;
                }
            });

            slotCount++;
        }

        for (int i = 0; i < 45; i++) {
            if (this.executors.containsKey(i)) continue;

            setItem(i, getFillItem());
        }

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
        return round(this.faction.getAltPlayers().size() / 52);
    }

    private ItemStack getFillItem() {
        return itemLibrary.create(ItemIcons.ALT_MENU_FILL);
    }

}
