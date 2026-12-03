package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.*;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.menu.MenuPage;
import com.massivecraft.factions.modules.records.FactionActionRecord;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.List;

public class AuditLogMenu extends Menu {

    private Player player;
    private FPlayer fPlayer;
    private Faction faction;
    private FactionAction type;

    private int page;

    public AuditLogMenu(Player player, FactionAction type) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getAuditLogPanelTitle().replace("<log-type>", type.name()),
                6,
                MenuType.AUDIT_LOGS
        );

        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = this.fPlayer.getFaction();
        this.type = type;
        this.page = 1;


        init();
        menuUpdate(this::init);

        ItemStack PREVIOUS_BUTTON = ItemLibrary.getInstance().create(ItemIcons.PREVIOUS_PAGE);
        ItemStack NEXT_BUTTON = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);
        ItemStack ERROR = ItemLibrary.getInstance().create(ItemIcons.NO_PAGE);
        ItemStack BACK_BUTTON = ItemLibrary.getInstance().create(ItemIcons.GO_BACK);

        setItem(49, BACK_BUTTON, event -> {
            player.closeInventory();
            new AuditLogPanelMenu(player).displayMenu();
        });

        setItem(47, PREVIOUS_BUTTON, event -> {
            if (page > 1) {
                page--;
                fillEmptyBypass(getFillItem());
                init();
                return;
            }

            setItem(47, ERROR);
            restoreItemLater(47, PREVIOUS_BUTTON);
        });


        setItem(51, NEXT_BUTTON, event -> {
            if (getMaxPages() >= page) {
                page++;
                fillEmptyBypass(getFillItem());
                init();
                return;
            }

            setItem(51, ERROR);
            restoreItemLater(51, NEXT_BUTTON);
        });
    }

    public void init() {


        List<FactionActionRecord> records = Records.getInstance().getAllRecords(faction).getSorted(type);

        MenuPage pages = MathUtility.getPageNumber(records.size(), page, 45);

        int slotCount = 0;

        Collections.reverse(records);

        for (FactionActionRecord record : records.subList(pages.getStart(), pages.getEnd())) {

            setItem(slotCount,  record.getItemLog());

            slotCount++;
        }

        fillEmpty(getFillItem());
    }

    private ItemStack getFillItem() {
        return ItemLibrary.getInstance().create(ItemIcons.AUDIT_LOG_FILL);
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
        return round(Records.getInstance().getRecords(faction, type).size() / 45);
    }



}
