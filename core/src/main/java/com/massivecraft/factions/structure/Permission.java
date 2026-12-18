package com.massivecraft.factions.structure;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.integration.permissions.PermissionHook;
import org.bukkit.command.CommandSender;

public enum Permission {

    // NEW
    MENU("menu"),
    API("api"),
    API_HOOKS("api.hooks"),
    ACTIVITY("activity"),
    CONTRIBUTIONS("contributions"),
    CHECK("check"),
    CHECK_WALLS("check.walls"),
    CHECK_BUFFERS("check.buffers"),
    CHECKS("checks"),
    CHECKS_TOP("checks.top"),
    ALERT("alert"),
    PANIC("panic"),
    ALERTS("alerts"),
    ALERTS_SETTINGS("alerts.settings"),
    RALLY("rally"),
    RALLY_SET("rally.set"),
    RALLY_CLEAR("rally.clear"),
    PING("ping"),
    DEFENSE("defense"),
    WILD_TELEPORT("wildteleport"),
    TERRITORY_TITLES("territorytitles"),
    MISSION("mission"),
    BANK("bank"),
    BANK_ADMIN("bank.admin"),
    SHIELDS("shields"),
    SHIELDS_ADMIN("shields.admin"),
    EXP("exp"),
    EXP_ADMIN("exp.admin"),
    TNT("tnt"),
    TNT_ADMIN("tnt.admin"),
    MONITOR_SPAWNERS("monitorspawners"),
    PARTICLES("particles"),
    STRIKES("strikes"),
    DISGUISE("disguise"),
    ROSTER("roster"),
    SETTINGS("settings"),
    RAID_TIMER("raidtimer"),
    POINTS("points"),
    MANAGE_POINTS("points.manage"),
    ALTS("alts"),
    AUDIT("audit"),
    DRAIN("drain"),
    FOCUS("focus"),
    HEALTH("health"),
    INVENTORY_SEE("inventorysee"),
    STRIKES_ADD("strikesadd"),
    CORNER("corner"),

    // CLAIMS Permissions
    MANAGE_SAFE_ZONE("managesafezone"),
    MANAGE_WAR_ZONE("managewarzone"),
    CLAIM("claim"),
    CLAIMAT("claimat"),
    CLAIM_LINE("claim.line"),
    CLAIM_RADIUS("claim.radius"),
    SHOWCLAIMS("showclaims"),
    BASEREGION("baseregion"),
    RAID_CLAIM("raidclaim"),

    OWNERSHIP_BYPASS("ownershipbypass"),
    ADMIN("admin"),
    ADMIN_ANY("admin.any"),
    AHOME("ahome"),
    ANNOUNCE("announce"),
    AUTOCLAIM("autoclaim"),
    AUTO_LEAVE_BYPASS("autoleavebypass"),
    BAN("ban"),
    BYPASS("bypass"),
    CONFIG("config"),
    CREATE("create"),
    DEFAULTRANK("defaultrank"),
    DEINVITE("deinvite"),
    DELHOME("delhome"),
    DESCRIPTION("description"),
    DISBAND("disband"),
    DISBAND_ANY("disband.any"),
    UNCLAIM("unclaim"),
    UNCLAIM_ALL("unclaimall"),

    // MEDIA Permissions
    DISCORD("discord"),
    PAYPALSET("setpaypal"),

    // FLY Permissions
    FLY_FLY("fly"),
    FLY_WILDERNESS("fly.wilderness"),
    FLY_SAFEZONE("fly.safezone"),
    FLY_WARZONE("fly.warzone"),
    FLY_ENEMY("fly.enemy"),
    FLY_ALLY("fly.ally"),
    FLY_TRUCE("fly.truce"),
    FLY_NEUTRAL("fly.neutral"),

    // CHAT Permissions
    CHAT("chat"),
    CHATSPY("chatspy"),
    TOGGLE_ALLIANCE_CHAT("togglealliancechat"),
    IGNORE("ignore"),
    UNIGNORE("unignore"),

    FTOP("top"),
    GRACE("grace"),
    HELP("help"),
    HOME("home"),
    INVITE("invite"),
    JOIN("join"),
    JOIN_ANY("join.any"),
    JOIN_OTHERS("join.others"),
    KICK("kick"),
    KICK_ANY("kick.any"),
    LEAVE("leave"),
    LIST("list"),
    LOCK("lock"),
    LOCKSPAWNERS("lockspawners"),
    MAP("map"),
    MAPHEIGHT("mapheight"),
    MOD("mod"),
    COLEADER("coleader"),
    MOD_ANY("mod.any"),
    COLEADER_ANY("coleader.any"),
    MODIFY_POWER("modifypower"),
    MONEY_WITHDRAW_ANY("money.withdraw.any"),
    MONITOR_LOGINS("monitorlogins"),
    NEAR("near"),
    OPEN("open"),
    OWNER("owner"),
    OWNERLIST("ownerlist"),
    RESERVE("reserve"),
    SET_PERMANENT("setpermanent"),
    SET_PERMANENTPOWER("setpermanentpower"),
    SHOW_INVITES("showinvites"),
    PERMISSIONS("permissions"),
    POWERBOOST("powerboost"),
    POWER("power"),
    POWER_ANY("power.any"),
    PROMOTE("promote"),
    RELATION("relation"),
    RELOAD("reload"),
    SAVE("save"),
    SETHOME("sethome"),
    SHOW("show"),
    STATUS("status"),
    STEALTH("stealth"),
    STUCK("stuck"),
    TAG("tag"),
    TITLE("title"),
    TITLE_COLOR("title.color"),

    VERSION("version"),
    SEECHUNK("seechunk"),
    SETWARP("setwarp"),
    SHOP("shop"),
    VAULT("vault"),
    RULES("rules"),
    UPGRADES("upgrades"),
    INSPECT("inspect"),
    TNTFILL("tntfill"),
    COORD("coords"),
    WARP("warp"),
    CHEST("chest");

    public final String node;

    Permission(final String node) {
        this.node = "factions." + node;
    }

    public boolean has(CommandSender sender, boolean informSenderIfNot) {
        return PermissionHook.getInstance().hasPermission(sender, this.node, informSenderIfNot);
    }

    public boolean has(CommandSender sender) {
        return has(sender, false);
    }
}
