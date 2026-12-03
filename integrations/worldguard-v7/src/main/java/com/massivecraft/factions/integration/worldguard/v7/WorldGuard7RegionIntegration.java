package com.massivecraft.factions.integration.worldguard.v7;

import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.regions.RegionIntegration;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public final class WorldGuard7RegionIntegration implements RegionIntegration {

    private static final String CHUNK_PROBE_ID = "__atlasfactions_chunk_probe__";

    private final WorldGuardPlugin worldGuard;

    public WorldGuard7RegionIntegration(Object dependency) {
        if (!(dependency instanceof WorldGuardPlugin)) {
            throw new IntegrationException("WorldGuard 7 dependency has an unexpected implementation type");
        }

        this.worldGuard = (WorldGuardPlugin) dependency;
    }

    @Override
    public String getId() {
        return "worldguard-v7";
    }

    @Override
    public String getName() {
        return "WorldGuard 7";
    }

    @Override
    public boolean canCombatInRegion(Player player) {
        Objects.requireNonNull(player, "player");

        LocalPlayer localPlayer = worldGuard.wrapPlayer(player);
        if (hasBypass(localPlayer)) return true;

        ApplicableRegionSet regions = query(player.getLocation());
        return regions.testState(localPlayer, Flags.PVP);
    }

    @Override
    public boolean canBuildInRegion(Player player, Location location) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(location, "location");

        LocalPlayer localPlayer = worldGuard.wrapPlayer(player);
        ApplicableRegionSet regions = query(location);
        if (regions.isVirtual() || regions.size() == 0) return false;
        if (hasBypass(localPlayer)) return true;

        return regions.testState(localPlayer, Flags.BUILD);
    }

    @Override
    public boolean isRegionInChunk(FLocation location) {
        Objects.requireNonNull(location, "location");
        World world = location.getWorld();
        if (world == null) throw new IntegrationException("WorldGuard region query referenced an unloaded world");

        return isRegionInChunk(world.getChunkAt((int) location.getX(), (int) location.getZ()));
    }

    @Override
    public boolean isRegionInChunk(Location location) {
        Objects.requireNonNull(location, "location");
        requireWorld(location);

        return isRegionInChunk(location.getChunk());
    }

    @Override
    public boolean isRegionInChunk(Chunk chunk) {
        Objects.requireNonNull(chunk, "chunk");

        World world = chunk.getWorld();
        RegionManager regionManager = requireRegionManager(world);

        return intersectsChunk(
                regionManager.getRegions().values(),
                chunk.getX(),
                chunk.getZ(),
                world.getMaxHeight()
        );
    }

    static boolean intersectsChunk(Collection<ProtectedRegion> regions, int chunkX, int chunkZ,
                                   int worldMaximumHeight) {
        int minimumX = chunkX << 4;
        int minimumZ = chunkZ << 4;
        int maximumX = minimumX + 15;
        int maximumZ = minimumZ + 15;
        List<ProtectedRegion> physicalRegions = new ArrayList<>();
        int minimumY = 0;
        int maximumY = Math.max(0, worldMaximumHeight - 1);

        for (ProtectedRegion region : regions) {
            if (!region.isPhysicalArea()) continue;

            physicalRegions.add(region);
            minimumY = Math.min(minimumY, region.getMinimumPoint().getBlockY());
            maximumY = Math.max(maximumY, region.getMaximumPoint().getBlockY());
        }

        if (physicalRegions.isEmpty()) return false;

        ProtectedCuboidRegion probe = new ProtectedCuboidRegion(
                CHUNK_PROBE_ID,
                BlockVector3.at(minimumX, minimumY, minimumZ),
                BlockVector3.at(maximumX, maximumY, maximumZ)
        );

        return !probe.getIntersectingRegions(physicalRegions).isEmpty();
    }

    @Override
    public void close() {}

    private ApplicableRegionSet query(Location location) {
        requireWorld(location);
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        RegionQuery query = container.createQuery();

        return query.getApplicableRegions(BukkitAdapter.adapt(location));
    }

    private boolean hasBypass(LocalPlayer player) {
        return WorldGuard.getInstance().getPlatform().getSessionManager().hasBypass(player, player.getWorld());
    }

    private World requireWorld(Location location) {
        World world = location.getWorld();
        if (world == null) throw new IntegrationException("WorldGuard region query has no world");

        return world;
    }

    private RegionManager requireRegionManager(World world) {
        RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
        RegionManager regionManager = container.get(BukkitAdapter.adapt(world));
        if (regionManager == null) {
            throw new IntegrationException("WorldGuard 7 region data is unavailable for world " + world.getName());
        }

        return regionManager;
    }
}
