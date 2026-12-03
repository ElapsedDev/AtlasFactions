package com.massivecraft.factions.structure;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

public class FactionWarp {

    private String name;
    private Location location;
    private String password;
    private ItemStack icon;

    public FactionWarp(String name, Location location, String password, ItemStack icon) {
        this.location = location;
        this.password = password;
        this.icon = icon;
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public ItemStack getIcon() {
        return icon;
    }

    public void setIcon(ItemStack icon) {
        this.icon = icon;
    }

}
