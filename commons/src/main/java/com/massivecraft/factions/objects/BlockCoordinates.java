package com.massivecraft.factions.objects;

public class BlockCoordinates {

    int x, y, z;

    String world;

    public BlockCoordinates(int x, int y, int z, String world) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.world = world;
    }

    @Override
    public boolean equals(final Object object) {
        if (this == object) {
            return true;
        } else if (object == null || this.getClass() != object.getClass()) {
            return false;
        }
        BlockCoordinates coordinates = (BlockCoordinates) object;
        return coordinates.getWorld().equals(this.world) && coordinates.getX() == this.x && coordinates.getY() == this.y && coordinates.getZ() == this.z;
    }

    @Override
    public int hashCode() {
        return 31 * this.x + this.y + this.z + this.world.hashCode();
    }

    @Override
    public String toString() {
        return this.x + "," + this.y + "," + this.z + ":" + this.world;
    }

    public String getWorld() {
        return this.world;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

}
