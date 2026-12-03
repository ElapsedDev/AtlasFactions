package com.massivecraft.factions.integration.essentials;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.UUID;

public interface EssentialsIntegration extends IntegrationAdapter {

    boolean canFly(Player player);

    boolean handleTeleport(Player player, Location location);

    boolean isVanished(Player player);

    default Collection<EssentialsHome> getOnlineHomes() {
        return Collections.emptyList();
    }

    default boolean deleteHome(UUID ownerId, String homeName) {
        return false;
    }

    String getIntegrationName();

    @Override
    default String getName() {
        return getIntegrationName();
    }
}
