package com.massivecraft.factions.elapsed.objects;

import com.massivecraft.factions.FLocation;
import org.bukkit.Location;

import java.util.HashSet;
import java.util.Set;

public class Region {

	private Set<com.massivecraft.factions.objects.ChunkCoordinates> claims;

	public Region() {
		this.claims = new HashSet<>();
	}

	public Set<com.massivecraft.factions.objects.ChunkCoordinates> getClaims() {
		return claims;
	}

	public synchronized boolean isEmpty() {
		return claims.isEmpty();
	}

	public synchronized Set<com.massivecraft.factions.objects.ChunkCoordinates> snapshotClaims() {
		return new HashSet<>(claims);
	}

//    @Getter
//    private ChunkCoordinates min, max;
//
//    private transient ChunkCoordinates corner1, corner2;

	public synchronized boolean isInside(com.massivecraft.factions.objects.ChunkCoordinates location) {
		return this.claims.contains(location);
		//        return location.getX() <= max.getX() && location.getX() >= min.getX() && location.getZ() <= max.getZ() && location.getZ() >= min.getZ() && location.getWorld().equals(max.getWorld());
	}

	public synchronized boolean isInside(FLocation location) {
		return this.claims.contains(new com.massivecraft.factions.objects.ChunkCoordinates((int) location.getX(), (int) location.getZ(), location.getWorldName()));
//        return location.getX() <= max.getX() && location.getX() >= min.getX() && location.getZ() <= max.getZ() && location.getZ() >= min.getZ() && location.getWorldName().equals(max.getWorld());
	}

	public synchronized boolean isInside(Location location) {
		return this.claims.contains(new com.massivecraft.factions.objects.ChunkCoordinates((int) location.getX(), (int) location.getZ(), location.getWorld().getName()));
		//        return location.getX() <= max.getX() && location.getX() >= min.getX() && location.getZ() <= max.getZ() && location.getZ() >= min.getZ() && location.getWorld().equals(max.getWorld());
	}


	public synchronized void removeClaim(FLocation location) {
		this.claims.remove(new com.massivecraft.factions.objects.ChunkCoordinates((int) location.getX(), (int) location.getZ(), location.getWorldName()));
	}

	public synchronized void removeClaim(com.massivecraft.factions.objects.ChunkCoordinates chunk) {
		this.claims.remove(chunk);
	}

	public synchronized void addClaim(com.massivecraft.factions.objects.ChunkCoordinates chunk) {
		this.claims.add(chunk);
	}

	public synchronized void addClaim(FLocation location) {
		this.claims.add(new com.massivecraft.factions.objects.ChunkCoordinates((int) location.getX(), (int) location.getZ(), location.getWorldName()));
	}

	public synchronized void reset() {
		this.claims.clear();
	}

//    public void setCorner1(ChunkCoordinates chunk) {
//
//        corner1 = chunk;
//
//        if (corner2 != null) {
//            int minX = Math.min(corner1.getX(), corner2.getX());
//            int minZ = Math.min(corner1.getZ(), corner2.getZ());
//            int maxX = Math.max(corner1.getX(), corner2.getX());
//            int maxZ = Math.max(corner1.getZ(), corner2.getZ());
//
//            this.max = new ChunkCoordinates(maxX, maxZ, chunk.getWorld());
//            this.min = new ChunkCoordinates(minX, minZ, chunk.getWorld());
//        }
//    }
//
//    public void setCorner2(ChunkCoordinates chunk) {
//
//        corner2 = chunk;
//
//        if (corner1 != null) {
//            int minX = Math.min(corner1.getX(), corner2.getX());
//            int minZ = Math.min(corner1.getZ(), corner2.getZ());
//            int maxX = Math.max(corner1.getX(), corner2.getX());
//            int maxZ = Math.max(corner1.getZ(), corner2.getZ());
//
//            this.max = new ChunkCoordinates(maxX, maxZ, chunk.getWorld());
//            this.min = new ChunkCoordinates(minX, minZ, chunk.getWorld());
//        }
//    }

}
