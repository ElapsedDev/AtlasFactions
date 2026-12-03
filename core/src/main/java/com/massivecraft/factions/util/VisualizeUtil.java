package com.massivecraft.factions.util;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class VisualizeUtil {

    private static final ConcurrentMap<UUID, Set<Location>> PLAYER_LOCATIONS = new ConcurrentHashMap<>();

    private static Set<Location> getPlayerLocations(Player player) {
        return getPlayerLocations(player.getUniqueId());
    }

    private static Set<Location> getPlayerLocations(UUID uuid) {
        return PLAYER_LOCATIONS.computeIfAbsent(uuid, ignored -> ConcurrentHashMap.newKeySet());
    }

    @SuppressWarnings("deprecation")
    public static void addLocation(Player player, Location location, Material type, byte data) {
        getPlayerLocations(player).add(location);
        player.sendBlockChange(location, type, data);
    }

    @SuppressWarnings("deprecation")
    public static void addLocation(Player player, Location location, Material material) {
        getPlayerLocations(player).add(location);
        player.sendBlockChange(location, material, (byte) 0);
    }


    @SuppressWarnings("deprecation")
    public static void addLocations(Player player, Collection<Location> locations, Material material) {
        Set<Location> ploc = getPlayerLocations(player);
        for (Location location : locations) {
            ploc.add(location);
            player.sendBlockChange(location, material, (byte) 0);
        }
    }

    @SuppressWarnings("deprecation")
    public static void addBlocks(Player player, Collection<Block> blocks, Material material) {
        Set<Location> ploc = getPlayerLocations(player);
        for (Block block : blocks) {
            Location location = block.getLocation();
            ploc.add(location);
            player.sendBlockChange(location, material, (byte) 0);
        }
    }

    @SuppressWarnings("deprecation")
    public static void clear(Player player) {
        Set<Location> locations = PLAYER_LOCATIONS.remove(player.getUniqueId());
        if (locations == null) return;

        for (Location location : locations) {
            if (location.getWorld() == null) continue;

            Block block = location.getWorld().getBlockAt(location);
            player.sendBlockChange(location, block.getType(), block.getData());
        }
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId != null) PLAYER_LOCATIONS.remove(playerId);
    }

    public static void clearAll() {
        PLAYER_LOCATIONS.clear();
    }

}
