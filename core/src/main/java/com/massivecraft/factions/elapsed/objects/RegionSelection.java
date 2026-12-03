package com.massivecraft.factions.elapsed.objects;

import com.massivecraft.factions.FLocation;
import lombok.Getter;
import org.bukkit.Location;

public class RegionSelection {

    @Getter
    private com.massivecraft.factions.objects.ChunkCoordinates min, max;
    private transient com.massivecraft.factions.objects.ChunkCoordinates corner1, corner2;

    public boolean isInside(com.massivecraft.factions.objects.ChunkCoordinates location) {
        return location.getX() <= max.getX() && location.getX() >= min.getX() && location.getZ() <= max.getZ() && location.getZ() >= min.getZ() && location.getWorld().equals(max.getWorld());
    }

    public boolean isInside(FLocation location) {
        return location.getX() <= max.getX() && location.getX() >= min.getX() && location.getZ() <= max.getZ() && location.getZ() >= min.getZ() && location.getWorldName().equals(max.getWorld());
    }

    public boolean isInside(Location location) {
        return location.getX() <= max.getX() && location.getX() >= min.getX() && location.getZ() <= max.getZ() && location.getZ() >= min.getZ() && location.getWorld().equals(max.getWorld());
    }

    public void reset() {
        this.corner1 = null;
        this.corner2 = null;
        this.min = null;
        this.max = null;
    }

    public void setCorner1(com.massivecraft.factions.objects.ChunkCoordinates chunk) {

        corner1 = chunk;

        if (corner2 != null) {
            int minX = Math.min(corner1.getX(), corner2.getX());
            int minZ = Math.min(corner1.getZ(), corner2.getZ());
            int maxX = Math.max(corner1.getX(), corner2.getX());
            int maxZ = Math.max(corner1.getZ(), corner2.getZ());

            this.max = new com.massivecraft.factions.objects.ChunkCoordinates(maxX, maxZ, chunk.getWorld());
            this.min = new com.massivecraft.factions.objects.ChunkCoordinates(minX, minZ, chunk.getWorld());
        }
    }

    public void setCorner2(com.massivecraft.factions.objects.ChunkCoordinates chunk) {

        corner2 = chunk;

        if (corner1 != null) {
            int minX = Math.min(corner1.getX(), corner2.getX());
            int minZ = Math.min(corner1.getZ(), corner2.getZ());
            int maxX = Math.max(corner1.getX(), corner2.getX());
            int maxZ = Math.max(corner1.getZ(), corner2.getZ());

            this.max = new com.massivecraft.factions.objects.ChunkCoordinates(maxX, maxZ, chunk.getWorld());
            this.min = new com.massivecraft.factions.objects.ChunkCoordinates(minX, minZ, chunk.getWorld());
        }
    }

}
