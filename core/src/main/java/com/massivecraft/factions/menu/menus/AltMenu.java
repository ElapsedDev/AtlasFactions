package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.HeadBuilder;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class AltMenu extends Menu {

    private static final int PAGE_SIZE = 45;
    private final Faction faction;
    private final ItemLibrary itemLibrary;
    private int page;

    public AltMenu(Player player) {
        super(player, AtlasConfig.getInstance().getMenu().getAltTitle(), 6, MenuType.FACTION_ALTS);
        faction = FPlayers.getInstance().getByPlayer(player).getFaction();
        itemLibrary = ItemLibrary.getInstance();
        init();
        menuUpdate(this::init);
    }

    public void init() {
        Player player = getPlayer();
        if (player == null) return;

        CommandContext context = new CommandContext(player, Collections.emptyList(), "list");
        CommandRequirements access = FactionsPlugin.getInstance().getBaseCommand().cmdAlts.cmdAltList.requirements;
        if (context.faction != faction || !AtlasConfig.getInstance().getFaction().isAltCommand()
                || !access.computeRequirements(context, false)) {
            if (Menu.getMenu(player) == this) player.closeInventory();
            return;
        }

        List<FPlayer> alts = new ArrayList<>(faction.getAltPlayers());
        alts.sort(Comparator.comparing(FPlayer::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(FPlayer::getId));
        int lastPage = alts.isEmpty() ? 0 : (alts.size() - 1) / PAGE_SIZE;
        page = Math.min(page, lastPage);
        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, alts.size());
        for (int index = start; index < end; index++) {
            String name = alts.get(index).getName();
            setItem(index - start, itemLibrary.create(ItemIcons.ALT_MENU_LIST_ENTRY,
                    HeadBuilder.getInstance().getCustomPlayerSkull(name), new Refactor("<player>", name)));
        }

        ItemStack fill = itemLibrary.create(ItemIcons.ALT_MENU_FILL);
        for (int slot = end - start; slot < getInventory().getSize(); slot++) {
            removeItem(slot, fill);
        }
        if (alts.isEmpty()) setItem(22, itemLibrary.create(ItemIcons.ALT_MENU_EMPTY));

        if (page > 0) {
            setItem(47, itemLibrary.create(ItemIcons.PREVIOUS_PAGE), event -> {
                page--;
                init();
            });
        }
        if (page < lastPage) {
            setItem(51, itemLibrary.create(ItemIcons.NEXT_PAGE), event -> {
                page++;
                init();
            });
        }
    }
}
