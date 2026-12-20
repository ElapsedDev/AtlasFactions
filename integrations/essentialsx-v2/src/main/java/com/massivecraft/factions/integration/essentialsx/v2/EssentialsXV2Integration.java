package com.massivecraft.factions.integration.essentialsx.v2;

import com.earth2me.essentials.Trade;
import com.earth2me.essentials.api.IAsyncTeleport;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.essentials.EssentialsHome;
import com.massivecraft.factions.integration.essentials.EssentialsIntegration;
import net.ess3.api.IEssentials;
import net.ess3.api.IUser;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.metadata.MetadataValue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class EssentialsXV2Integration implements EssentialsIntegration {

    private final IEssentials essentials;
    private final String dependencyVersion;
    private final Logger logger;

    public EssentialsXV2Integration(Object dependency, String dependencyVersion, Logger logger) {
        if (!(dependency instanceof IEssentials)) {
            throw new IntegrationException("Detected Essentials plugin has an incompatible main class");
        }

        this.essentials = (IEssentials) dependency;
        this.dependencyVersion = Objects.requireNonNull(dependencyVersion, "dependencyVersion");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public String getId() {
        return "essentialsx-v2";
    }

    @Override
    public boolean canFly(Player player) {
        return false;
    }

    @Override
    public boolean handleTeleport(Player player, Location location) {
        if (player == null || location == null || location.getWorld() == null) return false;

        IUser user = essentials.getUser(player);
        if (user == null) return false;

        IAsyncTeleport teleport = user.getAsyncTeleport();
        if (teleport == null) return false;

        CompletableFuture<Boolean> result = new CompletableFuture<>();

        try {
            teleport.teleport(
                    location.clone(),
                    new Trade(BigDecimal.ZERO, essentials),
                    PlayerTeleportEvent.TeleportCause.PLUGIN,
                    result
            );
        } catch (RuntimeException | LinkageError failure) {
            throw new IntegrationException("EssentialsX rejected teleport initialization", failure);
        }

        UUID playerId = player.getUniqueId();
        result.whenComplete((success, failure) -> {
            if (failure != null) {
                logger.log(Level.WARNING, "EssentialsX teleport failed for player " + playerId + ".", failure);
            }
        });
        return true;
    }

    @Override
    public boolean isVanished(Player player) {
        if (player == null) return false;

        IUser user = essentials.getUser(player);
        return (user != null && user.isVanished()) || hasVanishMetadata(player);
    }

    static boolean hasVanishMetadata(Player player) {
        // EssentialsX leaves a false metadata value behind when a player becomes visible.
        for (MetadataValue metadata : player.getMetadata("vanished")) {
            if (metadata != null && metadata.asBoolean()) return true;
        }

        return false;
    }

    @Override
    public Location getBackLocation(Player player, boolean hasArguments) {
        IUser user = essentials.getUser(player);
        if (user == null || (hasArguments && user.isAuthorized("essentials.back.others"))) return null;
        Location last = user.getLastLocation();
        return last == null ? null : last.clone();
    }

    @Override
    public Listener createBackListener(BiPredicate<Player, Location> takeRequest, BiPredicate<Player, Location> blocked) {
        return new BackTeleportListener(takeRequest, blocked);
    }

    @Override
    public Collection<EssentialsHome> getOnlineHomes() {
        List<EssentialsHome> homes = new ArrayList<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player == null || !player.isOnline()) continue;

            IUser user = essentials.getUser(player);
            if (user == null) continue;

            for (String homeName : user.getHomes()) {
                if (homeName == null || homeName.trim().isEmpty()) continue;

                try {
                    Location location = user.getHome(homeName);
                    if (location == null || location.getWorld() == null) continue;

                    homes.add(new EssentialsHome(player.getUniqueId(), homeName, location));
                } catch (Exception failure) {
                    logger.log(
                            Level.FINE,
                            "Could not inspect EssentialsX home " + homeName
                                    + " for player " + player.getUniqueId() + ".",
                            failure
                    );
                }
            }
        }

        return Collections.unmodifiableList(homes);
    }

    @Override
    public boolean deleteHomeIfUnchanged(EssentialsHome expected) {
        UUID ownerId = expected.getOwnerId();
        IUser user = essentials.getUser(ownerId);
        if (user == null || !user.getHomes().contains(expected.getName())) return false;
        try {
            if (!expected.getLocation().equals(user.getHome(expected.getName()))) return false;
        } catch (Exception failure) {
            throw new IntegrationException("Could not recheck EssentialsX home for player " + ownerId, failure);
        }
        return deleteHome(user, ownerId, expected.getName());
    }

    @Override
    public boolean deleteHome(UUID ownerId, String homeName) {
        if (ownerId == null || homeName == null || homeName.trim().isEmpty()) return false;

        IUser user = essentials.getUser(ownerId);
        return user != null && deleteHome(user, ownerId, homeName);
    }

    private boolean deleteHome(IUser user, UUID ownerId, String homeName) {
        try {
            user.delHome(homeName);
            return true;
        } catch (Exception failure) {
            throw new IntegrationException(
                    "EssentialsX rejected home deletion for player " + ownerId,
                    failure
            );
        }
    }

    @Override
    public String getIntegrationName() {
        return "EssentialsX " + dependencyVersion;
    }
}
