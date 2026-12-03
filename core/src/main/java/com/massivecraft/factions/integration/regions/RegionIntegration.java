package com.massivecraft.factions.integration.regions;

import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public interface RegionIntegration extends IntegrationAdapter {

    boolean canCombatInRegion(Player player);

    boolean canBuildInRegion(Player player, Location location);

    boolean isRegionInChunk(FLocation location);

    boolean isRegionInChunk(Location location);

    boolean isRegionInChunk(Chunk chunk);
}
