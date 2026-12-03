package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.util.WarmUpUtil;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

public class FactionWarpMenu extends Menu {

    private Faction faction;
    private FPlayer fPlayer;
    private Player player;

    public FactionWarpMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getWarpTitle(),
                AtlasConfig.getInstance().getMenu().getWarpRows(),
                MenuType.FACTION_WARPS
        );

        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = this.fPlayer.getFaction();

        init();

        menuUpdate(this::init);
    }

    public void init() {

        int count = 0;
        MenuSettings menu = AtlasConfig.getInstance().getMenu();
        double cost = menu.getWarpActivationCost();

        List<Integer> slots = menu.getWarpSlots();
        ItemStack emptySlot = ItemLibrary.getInstance().create(ItemIcons.WARP_EMPTY);

        for (int slot : slots) setItem(slot, emptySlot);
        
        for (Map.Entry<String, FactionWarp> data : faction.getWarps().entrySet()) {

            String name = data.getKey();
            FactionWarp warp = data.getValue();

            setItem(slots.get(count), getWarpItem(warp, menu), event -> {

                switch (event.getClick()) {
                    case MIDDLE:
                        new WarpIconMenu(getPlayer(), warp).displayMenu();
                        break;
                    case RIGHT:
                    case LEFT:

                        if (warp.getPassword().isEmpty()) {

                            if (!menu.isWarpCostEnabled() || fPlayer.isAdminBypassing()) {
                                teleportWarmup(name, fPlayer, menu.getWarpWarmup());
                                break;
                            }

                            if (!EconomyHook.getInstance().hasAtLeast(getPlayer(), cost)) break;

                            teleportWarmup(name, fPlayer, menu.getWarpWarmup());
                            EconomyHook.getInstance().modifyMoney(
                                    fPlayer,
                                    -cost,
                                    TL.COMMAND_FWARP_TOWARP.toString(),
                                    TL.COMMAND_FWARP_FORWARPING.toString()
                            );
                            break;
                        }

                        player.closeInventory();

                        fPlayer.setEnteringPassword(true, name);
                        TL.COMMAND_FWARP_PASSWORD_REQUIRED.send(fPlayer);

                        FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                                "faction-warp-password-timeout",
                                player,
                                menu.getWarpPasswordTimeoutSeconds() * 20L,
                                () -> {
                                    if (fPlayer.isEnteringPassword()) {
                                        TL.COMMAND_FWARP_PASSWORD_TIMEOUT.send(fPlayer);
                                        fPlayer.setEnteringPassword(false, "");
                                    }
                                }
                        );
                        break;
                }
            });

            count++;
        }

        for (int i = 0; i < getRows() * 9; i++) {
            if (slots.contains(i)) continue;
            setItem(i, ItemLibrary.getInstance().create(ItemIcons.WARP_FILL));
        }
    }

    private void teleportWarmup(final String warp, FPlayer fme, int warmUp) {
        WarmUpUtil.process(fme, WarmUpUtil.Warmup.WARP, TL.WARMUPS_NOTIFY_TELEPORT, warp, () -> {
            Player player = fme.getPlayer();
            if (player != null) {
                player.teleport(fme.getFaction().getWarp(warp).getLocation());
                TL.COMMAND_FWARP_WARPED.send(fme, new Refactor("<name>", warp));
            }
        }, warmUp);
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
