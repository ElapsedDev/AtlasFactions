package com.massivecraft.factions.integration.essentials;

import org.bukkit.Location;

import java.util.Objects;
import java.util.UUID;

public final class EssentialsHome {

    private final UUID ownerId;
    private final String name;
    private final Location location;

    public EssentialsHome(UUID ownerId, String name, Location location) {
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.name = Objects.requireNonNull(name, "name");
        this.location = Objects.requireNonNull(location, "location").clone();
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public Location getLocation() {
        return location.clone();
    }
}
