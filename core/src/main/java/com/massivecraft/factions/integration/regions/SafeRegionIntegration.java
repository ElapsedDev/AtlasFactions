package com.massivecraft.factions.integration.regions;

import com.massivecraft.factions.FLocation;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SafeRegionIntegration implements RegionIntegration {

    private final RegionIntegration delegate;
    private final Logger logger;
    private final Set<String> reportedOperations;

    SafeRegionIntegration(RegionIntegration delegate, Logger logger) {
        this.delegate = delegate;
        this.logger = logger;
        this.reportedOperations = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
    }

    @Override
    public String getId() {
        return delegate.getId();
    }

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public boolean canCombatInRegion(Player player) {
        try {
            return delegate.canCombatInRegion(player);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("combat permission", failure);
            return false;
        }
    }

    @Override
    public boolean canBuildInRegion(Player player, Location location) {
        try {
            return delegate.canBuildInRegion(player, location);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("build permission", failure);
            return false;
        }
    }

    @Override
    public boolean isRegionInChunk(FLocation location) {
        try {
            return delegate.isRegionInChunk(location);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("faction chunk overlap", failure);
            return true;
        }
    }

    @Override
    public boolean isRegionInChunk(Location location) {
        try {
            return delegate.isRegionInChunk(location);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("location chunk overlap", failure);
            return true;
        }
    }

    @Override
    public boolean isRegionInChunk(Chunk chunk) {
        try {
            return delegate.isRegionInChunk(chunk);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("Bukkit chunk overlap", failure);
            return true;
        }
    }

    @Override
    public void close() {
        delegate.close();
    }

    private void reportFailure(String operation, Throwable failure) {
        if (!reportedOperations.add(operation)) return;

        logger.log(
                Level.SEVERE,
                "Region integration " + delegate.getId() + " failed during " + operation
                        + "; AtlasFactions denied the protected decision.",
                failure
        );
    }
}
