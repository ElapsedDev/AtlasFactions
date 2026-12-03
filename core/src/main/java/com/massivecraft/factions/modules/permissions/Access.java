package com.massivecraft.factions.modules.permissions;

import com.massivecraft.factions.spi.PermissionPresentation;
import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;

public enum Access {
	
    ALLOW("Allow", ChatColor.GREEN),
    DENY("Deny", ChatColor.DARK_RED),
    ;

    private String name;
    private ChatColor color;

    Access(String name, ChatColor color) {
        this.name = name;
        this.color = color;
    }
    
    public Access getOpposite() {
    	return this == Access.ALLOW ? DENY : ALLOW;
    }

    /**
     * Case insensitive check for access.
     *
     * @param check
     * @return
     */
    public static Access fromString(String check) {
        for (Access access : values()) {
            if (access.name().equalsIgnoreCase(check)) {
                return access;
            }
        }

        return null;
    }
    
    public ItemStack build() {
        return PermissionPresentation.build(this);
    }

    public String getName() {
        return this.name;
    }

    public ChatColor getColor() {
        return color;
    }

    @Override
    public String toString() {
        return name();
    }

}
