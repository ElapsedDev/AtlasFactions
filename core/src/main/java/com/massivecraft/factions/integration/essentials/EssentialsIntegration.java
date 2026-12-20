package com.massivecraft.factions.integration.essentials;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import java.util.Collection;
import java.util.Collections;
import java.util.UUID;
import java.util.function.BiPredicate;

public interface EssentialsIntegration extends IntegrationAdapter {

    boolean canFly(Player player);

    boolean handleTeleport(Player player, Location location);

    boolean isVanished(Player player);

    /** Personal Essentials /back destination, or null when the command does not target the sender. */
    default Location getBackLocation(Player player, boolean hasArguments) {
        return null;
    }

    /** Bind a personal back request to a provider's warmup and recheck it before teleporting. */
    default Listener createBackListener(BiPredicate<Player, Location> takeRequest, BiPredicate<Player, Location> blocked) {
        return null;
    }

    default Collection<EssentialsHome> getOnlineHomes() {
        return Collections.emptyList();
    }

    default boolean deleteHome(UUID ownerId, String homeName) {
        return false;
    }

    /** Revalidate queued cleanup against the live home before removing it by name. */
    default boolean deleteHomeIfUnchanged(EssentialsHome expected) {
        for (EssentialsHome current : getOnlineHomes()) {
            if (expected.getOwnerId().equals(current.getOwnerId()) && expected.getName().equals(current.getName())) {
                return expected.getLocation().equals(current.getLocation())
                        && deleteHome(expected.getOwnerId(), expected.getName());
            }
        }
        return false;
    }

    String getIntegrationName();

    @Override
    default String getName() {
        return getIntegrationName();
    }
}
