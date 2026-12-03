package com.massivecraft.factions.commands.tnt;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.*;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.Dispenser;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CmdTntFill extends FCommand {

    public CmdTntFill() {
        super();

        addAlias("fill");

        this.requiredArgs.add("amount");
        this.requiredArgs.add("radius");

        this.requirements = new CommandRequirements.Builder(Permission.TNTFILL)
                .playerOnly()
                .withAction(PermissableAction.TNT_FILL)
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isTntFillCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        int amount = context.argAsInt(0, 0);

        if (amount <= 0) {
            amount = 1;
        }

        int radius = context.argAsInt(1, 0);
        int maxRadius = AtlasConfig.getInstance().getMenu().getTntFillMaxRadius();

        if (radius <= 0) {
            radius = 1;
        }

        if (radius > maxRadius) {
            radius = maxRadius;
        }

        fillTNT(context.fPlayer, context.player.getLocation(), radius, amount, true);
    }

    public int fillTNT(FPlayer player, Location location, int radius, int amount, boolean fill) {

        int dispenserCount = 0;
        int tntCount = 0;
        long cachedValue = player.getFaction().getTNT();
        boolean strictFill = AtlasConfig.getInstance().getMenu().isStrictTntFill();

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

                    if (contentAmount >= 576 ) continue;

                    if (strictFill && contentAmount >= amount) continue;

                    contentAmount = strictFill ? amount - contentAmount : 576 - contentAmount;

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
            TL.COMMAND_VAULT_TNT_FILLED.send(player, new Refactor("<tnt>", tntCount), new Refactor("<dispenser>", dispenserCount));
        } else {
            player.getFaction().depositTNT(tntCount);
            TL.COMMAND_VAULT_TNT_UNFILLED.send(player, new Refactor("<tnt>", tntCount), new Refactor("<dispenser>", dispenserCount));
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
    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_TNT_FILL_DESCRIPTION;
    }

}
