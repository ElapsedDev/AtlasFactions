package com.massivecraft.factions.listeners;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.objects.ChunkCoordinates;
import com.massivecraft.factions.elapsed.objects.RegionSelection;
import com.massivecraft.factions.event.LandUnclaimAllEvent;
import com.massivecraft.factions.event.LandUnclaimEvent;
import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Chunk;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class FactionRegionListener implements Listener {

    private static final ConcurrentMap<UUID, RegionSelection> CACHED_REGIONS = new ConcurrentHashMap<>();

    public static RegionSelection getOrCreateSelection(UUID playerId) {
        return CACHED_REGIONS.computeIfAbsent(playerId, ignored -> new RegionSelection());
    }

    public static RegionSelection getSelection(UUID playerId) {
        return CACHED_REGIONS.get(playerId);
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId != null) CACHED_REGIONS.remove(playerId);
    }

    public static void clearAll() {
        CACHED_REGIONS.clear();
    }

    static int getSelectionCount() {
        return CACHED_REGIONS.size();
    }

    @EventHandler
    public void onUnClaim(LandUnclaimAllEvent event) {

        Faction faction = event.getFaction();

        faction.clearBaseRegion();
    }

    @EventHandler
    public void onUnClaim(LandUnclaimEvent event) {

        Faction faction = event.getFaction();

        if (faction.isInsideBaseRegion(event.getLocation())) {
            faction.getBaseRegion().removeClaim(event.getLocation());
        }
    }

    @EventHandler
    public void onRegionSelection(PlayerInteractEvent event) {

        Player player = event.getPlayer();
        Action action = event.getAction();

        if (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK) return;

        if (event.getItem() == null || event.getItem().getType() != XMaterial.GOLDEN_AXE.parseMaterial()) return;

        if (!Compatibility.get().hasItemData(event.getItem(), "REGION_WAND")) return;

        RegionSelection selection = getOrCreateSelection(player.getUniqueId());

        Chunk chunk = event.getClickedBlock().getChunk();
        ChunkCoordinates chunkCoordinates = new ChunkCoordinates(chunk.getX(), chunk.getZ(), chunk.getWorld().getName());

        if (action == Action.RIGHT_CLICK_BLOCK) {
            selection.setCorner1(chunkCoordinates);
            TL.REGION_SELECTION_CORNER.send(player,
                    new Refactor("<pos>", 2),
                    new Refactor("<x>", chunkCoordinates.getX()),
                    new Refactor("<z>", chunkCoordinates.getZ()));
        } else {
            selection.setCorner2(chunkCoordinates);
            TL.REGION_SELECTION_CORNER.send(player,
                    new Refactor("<pos>", 1),
                    new Refactor("<x>", chunkCoordinates.getX()),
                    new Refactor("<z>", chunkCoordinates.getZ()));
        }
    }

    @EventHandler
    public void onItemDrop(PlayerDropItemEvent event) {

        ItemStack itemStack = event.getItemDrop().getItemStack();

        if (itemStack.getType() != XMaterial.GOLDEN_AXE.parseMaterial()) return;

        if (!Compatibility.get().hasItemData(itemStack, "REGION_WAND")) return;

        event.getItemDrop().remove();
    }

    @EventHandler
    public void onChestClose(InventoryCloseEvent event) {

        if (event.getInventory().getType() == InventoryType.PLAYER) return;

        for (ItemStack itemStack : event.getInventory().getContents()) {
            if (itemStack == null || !itemStack.hasItemMeta()) continue;
            if (!Compatibility.get().hasItemData(itemStack, "REGION_WAND")) continue;
            event.getInventory().remove(itemStack);
        }
    }

}
