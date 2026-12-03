package com.massivecraft.factions.objects;

public class ChunkCoordinates {

	int x, z;
	String world;

	public ChunkCoordinates() {}

	public ChunkCoordinates(int x, int z, String world) {
		this.x = x;
		this.z = z;
		this.world = world;
	}

	public ChunkCoordinates(long x, long z, String worldName) {
		this.x = (int) x;
		this.z = (int) z;
		this.world = worldName;
	}

	public int getX() {
		return x;
	}

	public int getZ() {
		return z;
	}

	public String getWorld() {
		return world;
	}

	@Override
	public boolean equals(final Object object) {
		if (this == object) {
			return true;
		} else if (object == null || this.getClass() != object.getClass()) {
			return false;
		}
		ChunkCoordinates coordinates = (ChunkCoordinates) object;
		return coordinates.getWorld().equals(this.world) && coordinates.getX() == this.x && coordinates.getZ() == this.z;
	}

	@Override
	public int hashCode() {
		return 31 * this.x + this.z + this.world.hashCode();
	}

	@Override
	public String toString() {
		return this.x + "," + this.z + ":" + this.world;
	}


	//  Aethonx - Raid timer optimization - Allow for a mutable version to reduce the amount of instances created.
	public ChunkCoordinates setValues(int x, int z, String world) {
		this.x = x;
		this.z = z;
		this.world = world;
		return this;
	}

}
