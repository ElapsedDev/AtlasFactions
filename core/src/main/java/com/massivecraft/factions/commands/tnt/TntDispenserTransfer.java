package com.massivecraft.factions.commands.tnt;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.modules.upgrades.FactionUpgrade;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.spi.TaskScheduler;
import lombok.Getter;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Dispenser;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

@Getter
public final class TntDispenserTransfer {

    private int dispensers;
    private int total;

    private TntDispenserTransfer() {
    }

    public static TntDispenserTransfer transfer(Faction faction, List<Chunk> chunks, Location center,
                                                int radius, int amount, boolean fill, boolean strict) {
        TntDispenserTransfer result = new TntDispenserTransfer();
        if (amount <= 0 || faction.isSystemFaction()) return result;

        for (Chunk chunk : chunks) {
            FLocation claim = new FLocation(chunk.getWorld().getName(), chunk.getX(), chunk.getZ());
            if (Board.getInstance().getFactionAt(claim) != faction) continue;

            for (BlockState tile : chunk.getTileEntities()) {
                if (!(tile instanceof Dispenser) || center.distanceSquared(tile.getLocation()) > (double) radius * radius) {
                    continue;
                }

                Inventory inventory = ((Dispenser) tile).getInventory();
                int moved;
                synchronized (faction) {
                    moved = fill ? load(faction, inventory, amount, strict) : unload(faction, inventory, amount);
                }
                if (moved > 0) {
                    result.dispensers++;
                    result.total += moved;
                }
            }
        }
        return result;
    }

    private static int load(Faction faction, Inventory inventory, int amount, boolean strict) {
        int requested = amount;
        if (strict) {
            for (ItemStack stack : inventory.getContents()) {
                if (stack != null && stack.getType() == Material.TNT) requested -= stack.getAmount();
            }
        }
        if (requested <= 0 || faction.getTNT() < requested) return 0;

        // Bukkit can mutate the input stack. The returned leftovers are the rejected quantity.
        int moved = Math.min(requested, inventory.getSize() * Material.TNT.getMaxStackSize());
        ItemStack items = new ItemStack(Material.TNT, moved);
        for (ItemStack leftover : inventory.addItem(items).values()) moved -= leftover.getAmount();
        if (moved > 0) faction.withdrawTNT(moved);
        return moved;
    }

    private static int unload(Faction faction, Inventory inventory, int amount) {
        FactionUpgrade storage = faction.getUpgrade(UpgradeType.TNT_STORAGE);
        if (storage == null) return 0;
        long space = storage.getExpansion() - Math.max(0L, faction.getTNT());
        if (space <= 0) return 0;

        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType() != Material.TNT || stack.getAmount() <= 0) continue;

            int moved = (int) Math.min(space, Math.min(amount, stack.getAmount()));
            int remaining = stack.getAmount() - moved;
            if (remaining == 0) {
                inventory.setItem(slot, null);
            } else {
                stack.setAmount(remaining);
                inventory.setItem(slot, stack);
            }
            faction.depositTNT(moved);
            return moved;
        }
        return 0;
    }

    public static List<Chunk> getChunks(Location location, int radius) {
        List<Chunk> chunks = new ArrayList<>();
        World world = location.getWorld();
        TaskScheduler scheduler = FactionsPlugin.getInstance().getTaskScheduler();
        int minX = (location.getBlockX() - radius) >> 4;
        int maxX = (location.getBlockX() + radius) >> 4;
        int minZ = (location.getBlockZ() - radius) >> 4;
        int maxZ = (location.getBlockZ() + radius) >> 4;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                // A synchronous fill may only inspect inventories owned by this region.
                if (scheduler.isOwnedByCurrentThread(new Location(world, x << 4, location.getY(), z << 4))) {
                    chunks.add(world.getChunkAt(x, z));
                }
            }
        }
        return chunks;
    }
}
