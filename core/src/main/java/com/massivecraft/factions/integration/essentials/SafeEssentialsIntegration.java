package com.massivecraft.factions.integration.essentials;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SafeEssentialsIntegration implements EssentialsIntegration {

    private final EssentialsIntegration delegate;
    private final Logger logger;
    private final Set<String> reportedOperations = Collections.newSetFromMap(new ConcurrentHashMap<>());

    SafeEssentialsIntegration(EssentialsIntegration delegate, Logger logger) {
        if (delegate == null) throw new NullPointerException("delegate");
        if (logger == null) throw new NullPointerException("logger");

        this.delegate = delegate;
        this.logger = logger;
    }

    @Override
    public String getId() {
        return delegate.getId();
    }

    @Override
    public boolean canFly(Player player) {
        if (player == null) return false;

        try {
            return delegate.canFly(player);
        } catch (RuntimeException | LinkageError failure) {
            reportOnce("flight state", failure);
            return false;
        }
    }

    @Override
    public boolean handleTeleport(Player player, Location location) {
        if (player == null || location == null) return false;

        try {
            return delegate.handleTeleport(player, location);
        } catch (RuntimeException | LinkageError failure) {
            reportOnce("teleport", failure);
            return false;
        }
    }

    @Override
    public boolean isVanished(Player player) {
        if (player == null) return false;

        try {
            return delegate.isVanished(player);
        } catch (RuntimeException | LinkageError failure) {
            reportOnce("vanish state", failure);
            return true;
        }
    }

    @Override
    public Location getBackLocation(Player player, boolean hasArguments) {
        if (player == null) return null;
        try {
            return delegate.getBackLocation(player, hasArguments);
        } catch (RuntimeException | LinkageError failure) {
            reportOnce("back location", failure);
            return null;
        }
    }

    @Override
    public Listener createBackListener(BiPredicate<Player, Location> takeRequest, BiPredicate<Player, Location> blocked) {
        return delegate.createBackListener(takeRequest, blocked);
    }

    @Override
    public Collection<EssentialsHome> getOnlineHomes() {
        try {
            Collection<EssentialsHome> homes = delegate.getOnlineHomes();
            return homes == null ? Collections.emptyList() : homes;
        } catch (RuntimeException | LinkageError failure) {
            reportOnce("home lookup", failure);
            return Collections.emptyList();
        }
    }

    @Override
    public boolean deleteHome(UUID ownerId, String homeName) {
        if (ownerId == null || homeName == null) return false;

        try {
            return delegate.deleteHome(ownerId, homeName);
        } catch (RuntimeException | LinkageError failure) {
            reportOnce("home deletion", failure);
            return false;
        }
    }

    @Override
    public boolean deleteHomeIfUnchanged(EssentialsHome expected) {
        try {
            return delegate.deleteHomeIfUnchanged(expected);
        } catch (RuntimeException | LinkageError failure) {
            reportOnce("home deletion", failure);
            return false;
        }
    }

    @Override
    public String getIntegrationName() {
        return delegate.getIntegrationName();
    }

    @Override
    public void close() {
        delegate.close();
    }

    private void reportOnce(String operation, Throwable failure) {
        if (reportedOperations.add(operation)) {
            logger.log(
                    Level.WARNING,
                    "Essentials integration failed during " + operation
                            + " (provider: " + delegate.getId() + ").",
                    failure
            );
        }
    }
}
