package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.tnt.CmdTntMenu;
import com.massivecraft.factions.commands.tnt.TntDispenserTransfer;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionTNTAction;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.List;

public class TNTFillMenu extends Menu {

    private int fill = 1;
    private int radius;

    private Player player;
    private FPlayer fPlayer;
    private Faction faction;

    public TNTFillMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getTntFillTitle(),
                AtlasConfig.getInstance().getMenu().getTntFillRows(),
                MenuType.TNTFILL
        );
        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = fPlayer.getFaction();

        this.radius = AtlasConfig.getInstance().getMenu().getTntFillRadiusIncrement();

        init();

        menuUpdate(this::init);
    }

    private boolean canFill() {
        FactionSettings settings = AtlasConfig.getInstance().getFaction();
        if (!player.isOnline() || !settings.isTntVaultCommand() || !settings.isTntFillCommand()) return false;
        CommandContext context = new CommandContext(player, Collections.emptyList(), "menu");
        CmdTntMenu command = FactionsPlugin.getInstance().getBaseCommand().cmdTnt.cmdTntMenu;
        return context.faction == faction && command.isEnabled(context)
                && command.requirements.computeRequirements(context, false);
    }

    private static int limitRadius(MenuSettings settings, int requested) {
        return Math.min(Math.max(1, requested), Math.max(0, settings.getTntFillMaxRadius()));
    }

    public void init() {
        if (!canFill()) {
            getInventory().clear();
            clearExecutors();
            return;
        }

        // TNT Information

        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        radius = limitRadius(settings, radius);
        ItemStack vaultInfo = ItemLibrary.getInstance().create(
                ItemIcons.TNT_FILL_INFORMATION,
                        new Refactor("<balance>", faction.getTNT()),
                        new Refactor("<radius>", radius),
                        new Refactor("<fill>", fill)
        );

        setItem(settings.getTntVaultInformationSlot(), vaultInfo);

        // TNT Fill
        ItemStack fillButton = ItemLibrary.getInstance().create(
                ItemIcons.TNT_FILL_ACTION,
                new Refactor("<amount>", fill)
        );

        setItem(settings.getTntFillSlot(), fillButton, event -> {

            if (!canFill()) return;
            // Configuration can reload between the last render and this click.
            radius = limitRadius(AtlasConfig.getInstance().getMenu(), radius);
            switch (event.getClick()) {
                case MIDDLE:
                    fill = fill == 1 ? 64 : 1;
                    init();
                    break;
                case LEFT:
                    int filled = this.fillTNT(this.fPlayer, player.getLocation(), radius, fill, true);
                    if (filled > 0) {
                        Records.getInstance().addRecord(faction, FactionAction.TNT, new FactionTNTAction(player, filled, false));
                    }
                    break;
                case RIGHT:
                    int took = this.fillTNT(this.fPlayer, player.getLocation(), radius, fill, false);
                    if (took > 0) {
                        Records.getInstance().addRecord(faction, FactionAction.TNT, new FactionTNTAction(player, took, true));
                    }
                    break;
            }

            init();
        });

        // Radius Button
        ItemStack radiusButton = ItemLibrary.getInstance().create(
                ItemIcons.TNT_FILL_RADIUS,
                        new Refactor("<max>", settings.getTntFillMaxRadius()),
                        new Refactor("<min>", limitRadius(settings, settings.getTntFillRadiusIncrement())),
                        new Refactor("<amount>", radius)
        );

        setItem(settings.getTntRadiusSlot(), radiusButton, event -> {

            if (!canFill()) return;
            MenuSettings current = AtlasConfig.getInstance().getMenu();
            int increments = limitRadius(current, current.getTntFillRadiusIncrement());
            radius = limitRadius(current, radius);
            switch (event.getClick()) {

                case MIDDLE:
                    radius = increments;
                    break;
                case LEFT:
                    if (radius > current.getTntFillMaxRadius() - increments) return;
                    radius += increments;
                    break;
                case RIGHT:
                    if (radius - increments < increments) return;
                    radius -= increments;
                    break;
            }

            init();
        });
    }


    public int fillTNT(FPlayer player, Location location, int radius, int amount, boolean fill) {

        TntDispenserTransfer result = TntDispenserTransfer.transfer(player.getFaction(), getChunks(location, radius),
                location, radius, amount, fill, false);
        String message = fill ? "&eFilled &c<tnt>x &eTNT (Dispensers <dispenser>)"
                : "&eTook &c<tnt>x &eTNT (Dispensers <dispenser>)";
        TL.message(player.getPlayer(), message, new Refactor("<tnt>", result.getTotal()),
                new Refactor("<dispenser>", result.getDispensers()));
        return result.getTotal();
    }

    public List<Chunk> getChunks(Location location, int radius) {
        return TntDispenserTransfer.getChunks(location, radius);
    }
}
