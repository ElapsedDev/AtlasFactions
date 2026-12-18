package com.massivecraft.factions.modules.coordination;

import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.util.AsciiCompass;
import lombok.Value;
import org.bukkit.Location;

@Value
public class Waypoint {

    String world;
    int x;
    int y;
    int z;
    long expiresAt;

    public Waypoint(Location location, long expiresAt) {
        this.world = location.getWorld().getName();
        this.x = location.getBlockX();
        this.y = location.getBlockY();
        this.z = location.getBlockZ();
        this.expiresAt = expiresAt;
    }

    public String position() {
        return TL.COMMAND_RALLY_POSITION.toString(new Refactor("<world>", world), new Refactor("<x>", x),
                new Refactor("<y>", y), new Refactor("<z>", z));
    }

    public boolean sameWorld(Location from) {
        return from.getWorld() != null && world.equals(from.getWorld().getName());
    }

    public String direction(Location from) {
        if (!sameWorld(from)) return TL.COMMAND_RALLY_OTHERWORLD.toString(new Refactor("<world>", world));
        double dx = (double) x - from.getBlockX();
        double dy = (double) y - from.getBlockY();
        double dz = (double) z - from.getBlockZ();
        long distance = Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
        String bearing = dx == 0 && dz == 0 ? ""
                : AsciiCompass.getCompassPointForDirection(Math.toDegrees(Math.atan2(-dx, dz))).name();
        return TL.COMMAND_RALLY_DIRECTION.toString(new Refactor("<distance>", distance),
                new Refactor("<direction>", bearing)).trim();
    }
}
