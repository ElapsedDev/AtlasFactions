package com.massivecraft.factions.integration.regions;

import com.massivecraft.factions.FLocation;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;

final class UnavailableRegionIntegration implements RegionIntegration {

    @Override
    public String getId() {
        return "region-unavailable";
    }

    @Override
    public String getName() {
        return "No region integration";
    }

    @Override
    public boolean canCombatInRegion(Player player) {
        return true;
    }

    @Override
    public boolean canBuildInRegion(Player player, Location location) {
        return false;
    }

    @Override
    public boolean isRegionInChunk(FLocation location) {
        return false;
    }

    @Override
    public boolean isRegionInChunk(Location location) {
        return false;
    }

    @Override
    public boolean isRegionInChunk(Chunk chunk) {
        return false;
    }

    @Override
    public void close() {}
}
