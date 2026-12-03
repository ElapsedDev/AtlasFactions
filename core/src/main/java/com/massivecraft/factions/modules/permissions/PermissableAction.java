package com.massivecraft.factions.modules.permissions;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.item.ItemKey;
import com.massivecraft.factions.spi.PermissionPresentation;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import org.bukkit.inventory.ItemStack;

public enum PermissableAction implements ItemKey {

    // DUMBO Permission
    CHUNK_BUSTER("chunk buster"),
    CREEPER("creeper"),

    // MEDIA
    PAYPAL_SET("set paypal"),
    DISCORD_SET("set discord"),

    // Alt Permissions
    ALT_LIST("list alts"),
    ALT_INVITE("invite/revoke Alts"),
    ALT_OPEN_CLOSE("open/close Your faction to alts"),
    ALT_KICK("kick alt"),

    // Bank Permissions
    BANK_DEPOSIT("deposit"),
    BANK_WITHDRAW("withdraw"),

    // TNT Permissions
    TNT_FILL("tnt fill"),
    TNT_DEPOSIT("deposit tnt"),
    TNT_WITHDRAW("withdraw tnt"),

    // CLAIM PERMISSIONS
    CLAIM("claim"),
    UNCLAIM("unclaim"),
    BASEREGION("set baseregion"),

    // DEFAULTS
    DESCRIPTION("changing your description"),
    DISBAND("disband"),
    OPEN("open"),
    TAG("change the tag"),
    HOME("home"),
    SETHOME("set home"),
    DELHOME("delete home"),
    WARP("warp"),
    SETWARP("set warp"),
    BUILD("build"),
    DESTROY("destroy"),

    // ROSTER
    INVITE("invite/deinvite"),
    KICK("kick"),
    PROMOTE("promote/demote"),
    BAN("ban/unban"),
    DEFAULT_RANK("set default rank"),

    // MISC
    SHIELDS("manage shields"),
    DRAIN("drain"),
    PERMISSION("manage permissions"),
    VAULT("access to vaults"),
    FLY("fly"),
    CHEST("chest"),
    DISGUISE("disguise"),
    ROSTER("roster"),
    SPAWNER_MINE("mine spawners"),
    SPAWNER_BUILD("place spawners"),
    LEVER("lever"),
    BUTTON("button"),
    DOOR("open doors"),
    CONTAINER("open chest/dispensers"),
    INVENTORY_SEE("inventory see"),
    MISSION_CONTROL("control missions"),
    AUDIT("view logs"),
    UPGRADES("manage upgrades"),
    RAID_CLAIM("manage & create raid claims"),
    FOCUS("control focus targeting");

    private final String name;

    PermissableAction(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public String getPath() {
        return "perm-settings.permission-items." + name();
    }

    /**
     * Case insensitive check for action.
     *
     * @param check
     * @return
     */
    public static PermissableAction fromString(String check) {
        for (PermissableAction permissableAction : values()) {
            if (permissableAction.name().equalsIgnoreCase(check)) {
                return permissableAction;
            }
        }

        return null;
    }

    private static int round(double d) { // 0.6
        int i = (int) d; // 0
        double result = d - (double) i; // 0.6
        if (result > 0.0 && result < 0.5) { // 0.6
            return d < 0 ? -(i + 1) : i + 1;
        } else {
            return d < 0 ? -i : i;
        }
    }

    public ItemStack build(FPlayer fme, Permissable permissable) {
        return PermissionPresentation.build(this, fme, permissable);
    }

    public String replacePlaceholers(String string, FPlayer fme, Permissable permissable) {
        return PermissionPresentation.replace(this, string, fme, permissable);
    }

    public boolean assertAccess(FPlayer fme) {
        return assertAccess(fme, null);
    }

    public boolean assertAccess(FPlayer fme, Faction target) {

        if (target == null) target = fme.getFaction();
        // Leader Check
        if (fme.getRelationTo(target) == Relation.MEMBER && fme.getRole() == Role.LEADER) return true;
        // Normal Check
        return target.getAccess(fme, this) == Access.ALLOW;
    }

}
