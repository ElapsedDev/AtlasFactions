package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.*;
import com.massivecraft.factions.config.AtlasConfig;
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
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.Dispenser;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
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

    public void init() {
        // TNT Information

        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        int max = settings.getTntFillMaxRadius();
        int increments = settings.getTntFillRadiusIncrement();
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

            switch (event.getClick()) {
                case MIDDLE:
                    fill = fill == 1 ? 64 : 1;
                    init();
                    break;
                case LEFT:
                    int filled = this.fillTNT(this.fPlayer, player.getLocation(), radius, fill, true);
                    Records.getInstance().addRecord(faction, FactionAction.TNT, new FactionTNTAction(player, filled, false));
                    break;
                case RIGHT:
                    int took = this.fillTNT(this.fPlayer, player.getLocation(), radius, fill, false);
                    Records.getInstance().addRecord(faction, FactionAction.TNT, new FactionTNTAction(player, took, true));
                    break;
            }

            init();
        });

        // Radius Button
        ItemStack radiusButton = ItemLibrary.getInstance().create(
                ItemIcons.TNT_FILL_RADIUS,
                        new Refactor("<max>", max),
                        new Refactor("<min>", increments),
                        new Refactor("<amount>", radius)
        );

        setItem(settings.getTntRadiusSlot(), radiusButton, event -> {

            switch (event.getClick()) {

                case MIDDLE:
                    radius = increments;
                    break;
                case LEFT:
                    if (radius + increments > max) return;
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

        int dispenserCount = 0;
        int tntCount = 0;
        long cachedValue = fPlayer.getFaction().getTNT();

        for (Chunk chunk : getChunks(location, radius)) {

            Faction faction = Board.getInstance().getFactionAt(new FLocation(chunk.getWorld().getName(), chunk.getX(), chunk.getZ()));

            if (!player.getFactionId().equalsIgnoreCase(faction.getId())) continue;

            for (BlockState tile : chunk.getTileEntities()) {

                if (!(tile instanceof Dispenser)) continue;

                if (location.toVector().distance(tile.getLocation().toVector()) > radius) continue;

                if (fill) {

                    if (faction.getTNT() < amount || cachedValue < amount) break;

                    int contentAmount = 0;

                    for (ItemStack content : ((Dispenser) tile).getInventory().getContents()) {

                        if (content == null || content.getType() == null) continue;
                        if (content.getType() != Material.TNT) continue;

                        contentAmount += content.getAmount();
                    }

                    if (contentAmount >= 576) continue;

                    contentAmount = 576 - contentAmount;

                    if (amount > contentAmount) {

                        ((Dispenser) tile).getInventory().addItem(new ItemStack(Material.TNT, contentAmount));

                        ++dispenserCount;

                        tntCount += contentAmount;
                        cachedValue -= contentAmount;
                    } else {

                        ((Dispenser) tile).getInventory().addItem(new ItemStack(Material.TNT, amount));

                        ++dispenserCount;

                        tntCount += amount;
                        cachedValue -= amount;
                    }
                } else {

                    for (ItemStack itemStack : ((Dispenser) tile).getInventory().getContents()) {

                        if (itemStack == null || itemStack.getType() != Material.TNT) continue;

                        if (amount == 1 && itemStack.getAmount() > 1) {
                            itemStack.setAmount(itemStack.getAmount() - 1);
                            tntCount += amount;
                        } else {
                            tntCount += itemStack.getAmount();
                            ((Dispenser) tile).getInventory().remove(itemStack);
                        }

                        ++dispenserCount;
                        break;
                    }
                }
            }
        }

        if (fill) {
            player.getFaction().withdrawTNT(tntCount);
            TL.message(fPlayer.getPlayer(), "&eFilled &c<tnt>x &eTNT (Dispensers <dispenser>)", new Refactor("<tnt>", tntCount), new Refactor("<dispenser>", dispenserCount));
        } else {
            player.getFaction().depositTNT(tntCount);
            TL.message(fPlayer.getPlayer(), "&eTook &c<tnt>x &eTNT (Dispensers <dispenser>)", new Refactor("<tnt>", tntCount), new Refactor("<dispenser>", dispenserCount));
        }

        return tntCount;
    }

    public List<Chunk> getChunks(Location location, int radius) {
        List<Chunk> chunks = new ArrayList<>();
        Chunk playerChunk = location.getChunk();
        if (radius <= 16) {
            radius += 20;
        }
        radius /= 16;
        for (int x = -radius; x <= radius; ++x) {
            for (int z = -radius; z <= radius; ++z) {
                chunks.add(playerChunk.getWorld().getChunkAt(playerChunk.getX() + x, playerChunk.getZ() + z));
            }
        }
        return chunks;
    }
}
