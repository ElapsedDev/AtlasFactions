package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.util.WarmUpUtil;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class FactionWarpMenu extends Menu {

    private final Faction faction;
    private final MemoryFPlayer fPlayer;
    private final Player player;
    private int page;

    public FactionWarpMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getWarpTitle(),
                Math.max(1, Math.min(6, AtlasConfig.getInstance().getMenu().getWarpRows())),
                MenuType.FACTION_WARPS
        );

        this.player = player;
        this.fPlayer = (MemoryFPlayer) FPlayers.getInstance().getByPlayer(player);
        this.faction = this.fPlayer.getFaction();

        init();

        menuUpdate(this::init);
    }

    public void init() {

        clearExecutors();
        getInventory().clear();
        if (fPlayer.getFaction() != faction) return;
        MenuSettings menu = AtlasConfig.getInstance().getMenu();
        double cost = menu.getWarpActivationCost();
        int size = getInventory().getSize();
        List<Integer> slots = new ArrayList<>();
        for (Integer slot : menu.getWarpSlots()) {
            if (slot >= 0 && slot < size && !slots.contains(slot)) slots.add(slot);
        }
        List<Map.Entry<String, FactionWarp>> warps = new ArrayList<>(faction.getWarps().entrySet());
        warps.sort(Map.Entry.comparingByKey());

        if (warps.size() > slots.size()) {
            // Reserve the corners only on paged layouts. A full custom layout still needs navigation.
            int next = size - 1;
            slots.remove(Integer.valueOf(0));
            slots.remove(Integer.valueOf(next));
            if (slots.isEmpty()) {
                for (int slot = 1; slot < next; slot++) slots.add(slot);
            }
            int last = (warps.size() - 1) / slots.size();
            page = Math.min(page, last);
            if (page > 0) setItem(0, ItemLibrary.getInstance().create(ItemIcons.PREVIOUS_PAGE), event -> {
                page--;
                init();
            });
            if (page < last) setItem(next, ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE), event -> {
                page++;
                init();
            });
        } else {
            page = 0;
        }

        ItemStack emptySlot = ItemLibrary.getInstance().create(ItemIcons.WARP_EMPTY);
        for (int slot : slots) setItem(slot, emptySlot);
        int start = page * slots.size();
        for (int i = start; i < Math.min(warps.size(), start + slots.size()); i++) {
            Map.Entry<String, FactionWarp> data = warps.get(i);
            String name = data.getKey();
            FactionWarp warp = data.getValue();

            setItem(slots.get(i - start), getWarpItem(warp, menu), event -> {
                if (fPlayer.getFaction() != faction || faction.getWarp(name) != warp) {
                    init();
                    return;
                }
                switch (event.getClick()) {
                    case MIDDLE:
                        new WarpIconMenu(getPlayer(), warp).displayMenu();
                        break;
                    case RIGHT:
                    case LEFT:

                        if (warp.getPassword().isEmpty()) {
                            double fee = menu.isWarpCostEnabled() && !fPlayer.isAdminBypassing() ? cost : 0;
                            WarmUpUtil.warp(fPlayer, faction, name, warp, menu.getWarpWarmup(), fee);
                            break;
                        }

                        player.closeInventory();

                        MemoryFPlayer.WarpPrompt prompt = fPlayer.beginWarpPrompt(name, warp);
                        TL.COMMAND_FWARP_PASSWORD_REQUIRED.send(fPlayer);

                        FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                                "faction-warp-password-timeout",
                                player,
                                menu.getWarpPasswordTimeoutSeconds() * 20L,
                                () -> {
                                    if (prompt.claim() && fPlayer.finishWarpPrompt(prompt)) {
                                        TL.COMMAND_FWARP_PASSWORD_TIMEOUT.send(fPlayer);
                                    }
                                }
                        );
                        break;
                }
            });
        }
        fillEmpty(ItemLibrary.getInstance().create(ItemIcons.WARP_FILL));
    }

    private ItemStack getWarpItem(FactionWarp warp, MenuSettings menu) {
        String cost = menu.isWarpCostEnabled()
                ? String.valueOf((int) menu.getWarpActivationCost())
                : "Disabled";

        return ItemLibrary.getInstance().create(
                ItemIcons.WARP_DEFAULT,
                warp.getIcon(),
                        new Refactor("<warp>", warp.getName()),
                        new Refactor("<warp-protected>", !warp.getPassword().isEmpty() ? "Enabled" : "Disabled"),
                        new Refactor("<warp-cost>", cost)
        );
    }

}
