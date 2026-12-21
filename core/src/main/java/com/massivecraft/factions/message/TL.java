package com.massivecraft.factions.message;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.logging.Level;

/**
 * An enum for requesting strings from the language file. The contents of this enum file may be subject to frequent
 * changes.
 */
public enum TL {

    /*
     * TL Settings
     */
    _AUTHOR("misc"),
    _RESPONSIBLE("misc"),
    _LANGUAGE("English"),
    _ENCODING("UTF-8"),
    _LOCALE("en_US"),
    _REQUIRESUNICODE("false"),
    _DEFAULT("true"),
    _STATE("complete"), //incomplete, limited, partial, majority, complete

    /**
     * Actions translations
     */
    ACTIONS_NOPERMISSION("&c<faction> does not allow you to <action>!"),
    ACTIONS_NOPERMISSIONPAIN("&cIt is painful to try to <action> in the territory of <faction>"),
    ACTIONS_OWNEDTERRITORYDENY("&cYou cant do that in this territory, it is owned by <owners>"),
    ACTIONS_OWNEDTERRITORYPAINDENY(
            "&eIt is painful to try to &c<action> &ein this territory, it is owned by &c<owners>"
    ),
    ACTIONS_NOFACTION("&cYou are not member of any faction."),

    ACTION_DENIED_SAFEZONE("&cYou can't use <action> in safezone!"),
    ACTION_DENIED_WARZONE("&cYou can't use <action> in warzone!"),
    ACTION_DENIED_WILDERNESS("&cYou can't use <action> in wilderness!$"),
    ACTION_DENIED_OTHER("&c<faction> does not allow you to <action> here!"),

    COMMAND_TASKS_DESCRIPTION("&eManage assignments, rotations and event duties"),
    COMMAND_ATTENDANCE_DESCRIPTION("&eCheck in and review weekly performance"),
    DUTY_UNAVAILABLE("&cThis duty is unavailable or you lack access."),
    DUTY_AMBIGUOUS_TARGET("&eA member is named All. Use &fplayer:All &efor that player or &f* &efor the whole faction."),
    DUTY_INVALID("&cCheck the members, target, timing, priority and board limits. Use /f tasks help."),
    DUTY_ASSIGNED("&aCreated <count> assignments. Review them in /f tasks team."),
    DUTY_UPDATED("&aDuty updated."),
    DUTY_GROUP("&e@<group> &7- &f<members>"),
    DUTY_REMINDER("&eYou have open duties. Check /f tasks for deadlines."),
    DUTY_INACTIVE("&e<count> members have been away for at least <days> days. See /f attendance team."),
    DUTY_HELP("&e/f tasks [team|history|groups] &7or &e/f attendance [team|groups|history]"),
    DUTY_MANAGE("&e/f tasks assign <player|player:name|@group|all|*> <minutes> <priority> <title>&r\\n&e/f tasks track <target> <walls|buffers|missions> <goal> <minutes> <priority> <title>&r\\n&e/f tasks group <name> <players...|->&r\\n&e/f tasks rotate @group <walls|buffers> <minutes> <shifts>&r\\n&e/f tasks event <target> <delay> <minutes> <title>"),
    DUTY_ACTIONS("&e/f tasks submit|approve|return|cancel <id> &7or &e/f attendance checkin <id>"),

    COMMAND_PROFILE_DESCRIPTION("&eView a published player profile"),
    COMMAND_LFF_DESCRIPTION("&eEdit, publish or browse Looking for Faction profiles"),
    COMMAND_RECRUIT_DESCRIPTION("&eBrowse recruiting factions or edit your listing"),
    COMMAND_APPLY_DESCRIPTION("&eApply to a recruiting faction"),
    COMMAND_APPLICATIONS_DESCRIPTION("&eReview applications or track your submissions"),
    COMMAND_RECRUIT_ADMIN_DESCRIPTION("&eModerate recruitment listings"),
    RECRUIT_UNAVAILABLE("&cThis listing or application is unavailable, or you lack access."),
    RECRUIT_EDITED("&aDraft saved. Publish it when you are ready."),
    RECRUIT_PUBLISHED("&aYour listing is live. It expires in <hours> hours."),
    RECRUIT_REMOVED("&eListing withdrawn."),
    RECRUIT_CANNOT_PUBLISH("&cCheck your roles, current choices, text limit, membership, listing status and publishing cooldown."),
    RECRUIT_INVALID("&cUse a configured choice or plain text within the limit. Use - to clear a field."),
    RECRUIT_USAGE("&e/f lff edit|publish|remove|browse or /f recruit edit|open|close|browse"),
    RECRUIT_APPLICATION_USAGE("&e/f applications mine|history|withdraw <tag> or accept|shortlist|decline|note <player> [text]"),
    RECRUIT_ADMIN_USAGE("&e/f recruitadmin remove|block|unblock player|faction <name>"),
    RECRUIT_MODERATED("&aRecruitment moderation updated."),
    RECRUIT_QUESTION("&e<number>. &f<question>"),
    RECRUIT_ANSWER("&e/f apply <tag> <answers> &7Separate answers with |"),
    RECRUIT_SUBMITTED("&aApplication sent to <tag>. Track it with /f applications mine."),
    RECRUIT_FAILED("&cCannot apply. Check your answers, membership, active invitations, limits and cooldown."),
    RECRUIT_INCOMING("&eNew application from <player>. Use /f applications to review it."),
    RECRUIT_DECISION("&eYour application to <tag> is now <status>."),
    RECRUIT_REVIEWED("&aApplication updated."),
    RECRUIT_WITHDRAWN("&aApplication withdrawn."),
    RECRUIT_HINT("&eUse /f <command>"),
    COMMAND_RAIDS_DESCRIPTION("&eReview active raids, reports and statistics"),
    COMMAND_RAIDS_USAGE("&e/f raids [history|stats]"),
    COMMAND_TOP_HISTORY_USAGE("&e/f top menu, /f top history [tag] or /f top compare [tag] <opponent>"),
    COMMAND_RAIDCONTROL_USAGE("&e/f rcontrol breach <defender>"),
    COMMAND_RAIDCONTROL_CONFIRMED("&aRecorded a confirmed breach for this raid."),
    COMMAND_RAIDCONTROL_UNAVAILABLE("&cNo eligible, unconfirmed raid for this defender."),
    COMMAND_RAIDCONTROL_DESCRIPTION("&eControl live raid timers"),
    COMMAND_WHITELIST_DESCRIPTION("&ePut factions in grace"),
    COMMAND_RAIDINFO_DESCRIPTION("&eView raid info on a faction"),
    COMMAND_FLY_PARTICLES_DISABLED("&eYou have disabled faction fly particles!"),
    COMMAND_FLY_PARTICLES_ENABLED("&eYou have enabled faction fly particles!"),
    COMMAND_MISSION_DISABLED("&eYou have disabled the faction mission!"),
    COMMAND_RAIDCONTROL_DISABLED("&eYou have disabled <faction> raid timer! Being raided by <raider>"),
    COMMAND_CORNER_DESCRIPTION("&eView all corner status from all worlds"),

    /*
     * Disguise Commands
     */
    COMMAND_DISGUISE_DESCRIPTION("&eManage your faction disguises"),
    COMMAND_DISGUISE_CHANGE("&eYou have disguised your faction as a <disguise>"),
    COMMAND_DISGUISE_CLEAR("&eYou have &bundisguised &eyour faction!"),

    /*
     * Log Commands
     */
    COMMAND_LOGS_DESCRIPTION("&eView your faction logs"),
    COMMAND_LOGS_INVALIDLOG("&cThis is an invalid log type!"),

    /*
     * Raid Commands
     */
    COMMAND_RAID_DESCRIPTION("&eView current live raids from your faction"),
    COMMAND_RAID_EMPTY("&cYou do not have any raids currently going on!"),
    COMMAND_RAID_CLAIM_DESCRIPTION("&eControl active raid claims for your faction"),
    COMMAND_RAID_CLAIM_MENU_OPEN("&eOpening the raid claims menu..."),
    COMMAND_RAID_CLAIM_CREATED("&eYou have created a raid claim at &eX:&3<x> &eZ:&3<z> &eWorld: &3<world>"),
    COMMAND_RAID_CLAIM_REMOVED("&eYou have removed a raid claim at &eX:&3<x> &eZ:&3<z> &eWorld: &3<world>"),
    COMMAND_RAID_CLAIM_EXPIRED(
            "&eYour raid claim at &eX:&3<x> &eZ:&3<z> &eWorld: &3<world>&e as successfully &cexpired"
    ),
    COMMAND_RAID_CLAIM_LIMIT("&eYour faction already has the &bmax &eamount of raid claims set &8(&b<max>&8)&e."),


    /*
     * Shield Messages
     */
    COMMAND_BASEREGION_INVALID_CLAIM_FOUND("&cFound an invalid claim and cancelled the base region!"),
    COMMAND_SHIELD_DESCRIPTION("&eControl your shield items"),
    COMMAND_BASEREGION_DESCRIPTION("&eSet your base region"),
    COMMAND_BASELINE_CLAIMED("&eYou have set &b<amount>&e chunks as your base region!"),
    COMMAND_SHIELD_LOCK_DESCRIPTION("&eDisable / Enabled factions from being able to change there shield"),
    COMMAND_SHIELD_LOCK_SELF_ENABLE("&eYou have successfully &aenabled &eshields, You can now set your shields!"),
    COMMAND_SHIELD_LOCK_SELF_DISABLE("&eYou have successfully &cdisabled &eshields, Change of shields is now locked!"),
    COMMAND_SHIELD_LOCK_ALL_ENABLE("&3<player> &ehas &aenabled &eshields, You can now set your shields!"),
    COMMAND_SHIELD_LOCK_ALL_DISABLE("&3<player> &ehas &cdisabled &eshields, Change of shields is now locked!"),
    COMMAND_SHIELD_LOCK_FAIL("&cYou cannot change your shield timer under lockdown!"),
    COMMAND_SHIELD_RESET_DESCRIPTION("&eReset a factions shield"),
    COMMAND_SHIELD_RESET_SELF_SUCCESS("&eYou have successfully reset &3<faction>'s&e shield!"),
    COMMAND_SHIELD_RESET_TARGET_SUCCESS("&eYour shield has been successfully reset by &3<player>"),
    /*
     * Ftop Messages
     */
    COMMAND_FTOP_DESCRIPTION("&eView the value of top factions"),
    COMMAND_FTOP_UPDATE("&eFaction Top has been updated"),
    COMMAND_FTOP_STARTED("&eFaction Top scan requested."),
    COMMAND_FTOP_UNRANKED("&7Your faction is unranked until its first complete scan."),
    COMMAND_FTOP_PARTIAL("&eFaction Top finished with incomplete scans. Previous scores are marked."),
    COMMAND_FTOP_UPDATING("&eFaction Top is currently updating"),

    /*
     * Mission Messages
     */
    COMMAND_MISSION_DESCRIPTION("&eView the missions"),
    COMMAND_MISSION_CONTRIBUTE("&6Current Mission Status : &e<status> / <required>"),
    COMMAND_MISSION_FINISH("&aYour faction has completed the mission!"),
    COMMAND_MISSION_START_EXTRA("&aYour faction has started a mission! <mission> <type> <amount>"),
    COMMAND_MISSION_START_NORMAL("&aYour faction has started a mission! <mission> <amount>"),

    /*
     * Inventory See Messages
     */
    COMMAND_INVENTORYSEE_PLAYEROFFLINE("&cThis player seems to be offline"),
    COMMAND_INVENTORYSEE_NOTSAMEFACTION("&cThis player is not in the same faction!"),
    COMMAND_INVENTORYSEE_DESCRIPTION("&eSee a players inventory"),

    /**
     * Command translations
     */
    COMMAND_USAGE_TEMPLATE_COLOR("&b"),
    COMMAND_USAGE_DESCRIPTION_COLOR("&3"),

    /*
     * Help Messages
     */
    COMMAND_HELP_404("&cThis page does not exist"),
    COMMAND_HELP_DESCRIPTION("&2Display a help page"),
    COMMAND_HELP_HELPFOR("&2Help for command \""),

    /*
     * Near Messages
     */
    COMMAND_NEAR_DESCRIPTION("&eGet nearby faction players in a radius."),
    COMMAND_NEAR_FORMAT("<player> &c(<distance>m)"),
    COMMAND_NEAR_USE_MSG("&bFaction members nearby"),

    /*
     * Admin Messages
     */
    COMMAND_CONTEXT_ADMINISTER_DIF_FACTION("&3<player> &eis not in the same &afaction&e as you."),
    COMMAND_CONTEXT_ADMINISTER_ADMIN_REQUIRED("&eOnly the faction &badmin&e can do that."),
    COMMAND_CONTEXT_ADMINISTER_SAME_RANK_CONTROL("&bModerators&e can't control each other..."),
    COMMAND_CONTEXT_ADMINISTER_MOD_REQUIRED("&eYou must be a faction &bmoderator&e to do that."),

    /*
     * Upgrade Messages
     */
    COMMAND_UPGRADES_DESCRIPTION("&eOpen the faction upgrade menu"),
    COMMAND_UPGRADES_MAXEDOUT("&eThis upgrade is maxed out!"),
    COMMAND_UPGRADES_PURCHASED("&eYou have upgraded &b<upgrade>&e and spent &b<points>"),

    /*
     * Promotion Messages
     */
    COMMAND_ADMIN_NOTMEMBER("&3<player> &eis not a member in your faction."),
    COMMAND_ADMIN_TARGETSELF("&eThe target player must not be yourself."),
    COMMAND_ADMIN_DEMOTES("&eYou have &cdemoted &3<victim> &efrom the position of faction admin."),
    COMMAND_ADMIN_DEMOTED("&eYou have been &cdemoted from the position of faction admin by &3<player>"),
    COMMAND_ADMIN_PROMOTES("&eYou have &apromoted &3<player> &eto the position of faction admin."),
    COMMAND_ADMIN_PROMOTED("&3<player> &egave &3<victim> &ethe leadership of &a<faction>."),
    COMMAND_ADMIN_DESCRIPTION("&eGranting someone leadership"),

    /*
     * Home Messages
     */
    COMMAND_AHOME_DESCRIPTION("&eSend a player to their f home"),
    COMMAND_AHOME_NOHOME("&3<player> &edoes not have an f home."),
    COMMAND_AHOME_SUCCESS("&3<player> &ewas sent to their f home."),
    COMMAND_AHOME_OFFLINE("&3<player> &eis offline."),
    COMMAND_AHOME_TARGET("&eYou were sent to your f home."),

    COMMAND_HOME_NOHOME("&eYour faction does &cnot &ehave a home."),
    COMMAND_HOME_INENEMY(
            "&eYou can &cnot &eteleport to your &bfaction &ehome while in the territory of an &cenemy &efaction."
    ),
    COMMAND_HOME_WRONGWORLD("&eYou can &cnot &eteleport to your &bfaction &ehome while in a different world."),
    COMMAND_HOME_ENEMYNEAR(
            "&eYou can &cnot &eteleport to your &bfaction &ehome while an enemy is within &b<radius> &eblocks of you."
    ),
    COMMAND_HOME_DESCRIPTION("&eTeleport to the faction home"),

    COMMAND_SETHOME_NOTCLAIMED("&eSorry, your &bfaction &ehome can only be set inside your own claimed territory."),
    COMMAND_SETHOME_SET("&3<player> &ehas set the home for your faction. You can now use:"),
    COMMAND_SETHOME_SETOTHER("&eYou have set the home for the &b<faction> &efaction."),
    COMMAND_SETHOME_DESCRIPTION("&eSet the faction home"),

    COMMAND_DELHOME_NOTIFICATION("&3<player> &ehas delete the faction home"),
    COMMAND_DELHOME_DESCRIPTION("&cDelete the faction home"),

    /*
     * Announce Messages
     */
    COMMAND_ANNOUNCEMENT_DESCRIPTION("&eAnnounce a message to your faction."),
    COMMAND_ANNOUNCEMENT_TOP("&e--Unread Faction Announcements--"),
    COMMAND_ANNOUNCEMENT_BOTTOM("&e--Unread Faction Announcements--"),

    /*
     * Roster Messages
     */
    COMMAND_MENU_DESCRIPTION("&eOpen the faction dashboard"),
    COMMAND_ACTIVITY_DESCRIPTION("&eView member activity and playtime"),
    COMMAND_CONTRIBUTIONS_DESCRIPTION("&eView member contributions"),
    COMMAND_LEVELS_DESCRIPTION("&eView faction XP, levels and rewards"),
    COMMAND_ACHIEVEMENTS_DESCRIPTION("&eView faction achievements"),
    COMMAND_PERKS_DESCRIPTION("&eView or manage faction perks"),
    COMMAND_ACHIEVEMENTS_USAGE("&e/f achievements [progress|completed]"),
    COMMAND_PERKS_USAGE("&e/f perks [active|activate <id>|reset]"),
    COMMAND_PERKS_DENIED("&cYou cannot change this faction's perks."),
    COMMAND_PERKS_ACTIVATED("&aActivated <name>."),
    COMMAND_PERKS_RESET("&aCleared all active perks."),
    COMMAND_PERKS_LOCKED("&cUnknown or locked perk."),
    COMMAND_PERKS_FULL("&cNo free perk slots at this level."),
    COMMAND_PERKS_CONFLICT("&cA perk with this effect is already active."),
    COMMAND_PERKS_COOLDOWN("&cPerks can be changed again in <remaining>."),
    COMMAND_PERKS_EMPTY("&cThere are no selected perks."),
    COMMAND_PERKS_RAID("&cPerks are locked during raids."),
    PROGRESSION_ACHIEVEMENT("&aAchievement unlocked! &f<name> &7· <tier> &e+<xp> XP &7· &e+<points> points"),
    PROGRESSION_SHOWCASE("&6Honors &7· &f<honors>"),
    COMMAND_QUESTS_DESCRIPTION("&eView daily and weekly faction quests"),
    PROGRESSION_LEVEL_UP("&6Your faction reached level <level> &e(<name>) &6and earned <points> points."),
    PROGRESSION_QUEST_COMPLETE("&aQuest complete! &f<name> &7• &e+<xp> XP &7• &e+<points> points &7• Streak <streak>"),
    COMMAND_SHOP_LEVEL("&cYour faction must reach level <level> to buy this offer."),
    COMMAND_CHEST_BLACKLISTED("&cYou cannot store this item in the faction chest."),
    COMMAND_CHEST_UNPACK("&eTake the item out of the bundle before placing it in the faction chest."),
    COMMAND_API_DESCRIPTION("&eManage faction API access"),
    COMMAND_API_CONNECTED("&aGateway connected. Use /f api read <fingerprint> to approve a key."),
    COMMAND_API_OFFLINE("&eGateway awaiting synchronization."),
    COMMAND_API_USAGE("&eUse /f api read|hooks <fingerprint> or /f api revoke. Only approve your own fingerprint."),
    COMMAND_API_QUEUED("&eAPI request queued. Verify the change at the gateway."),
    COMMAND_API_BUSY("&cCannot queue that API request. Try again later."),
    COMMAND_LINK_DESCRIPTION("&eLink your Minecraft account to AtlasWeb"),
    COMMAND_LINK_USAGE("&eUse /f link [reset|revoke|chat|serverchat|control|profile|faction]."),
    COMMAND_LINK_PORTAL("COMMAND.LINK.PORTAL.STATUS", "&eAtlasWeb <option> is now <status>. Repeat the command to toggle it."),
    COMMAND_LINK_PORTAL_UNAVAILABLE("&cCheck your active web link, rank, permissions and server settings."),
    COMMAND_LINK_RESET("COMMAND.LINK.RESET.CODE", "&ePrivate AtlasWeb password reset code: &f<code>&e. Use only on Forgot password within five minutes. Never share it."),
    COMMAND_LINK_RESET_UNAVAILABLE("&ePassword recovery needs an active player link. Wait for the next sync and try again."),
    COMMAND_LINK_CODE("&eYour AtlasWeb code: &f<code>&e. Enter it only in your own account within five minutes. Never share it."),
    COMMAND_LINK_BUSY("&eLink unavailable. Check the gateway or run /f link revoke before linking again."),
    COMMAND_LINK_REVOKED("&eYour player link will be retired on the next gateway sync."),
    COMMAND_CHECK_DESCRIPTION("&eOpen the defense check panel"),
    COMMAND_CHECK_WALLS_DESCRIPTION("&eConfirm a wall check"),
    COMMAND_CHECK_BUFFERS_DESCRIPTION("&eConfirm a buffer check"),
    COMMAND_CHECKS_DESCRIPTION("&eReview recent checks for your faction or a member"),
    COMMAND_CHECKS_TOP_DESCRIPTION("&eCompare completed wall and buffer checks"),
    COMMAND_CHECK_PAUSED("&eChecks are paused during the configured grace or shield window."),
    COMMAND_CHECK_WALLS_LOCATION("&cStand in an owned chunk inside your base region to check walls."),
    COMMAND_CHECK_BUFFERS_LOCATION("&cStand in an owned chunk outside your base within <radius> chunks of it."),
    COMMAND_CHECK_COOLDOWN("&eYour faction can check <type> again in <time>."),
    COMMAND_CHECK_ACCEPTED("&aYou checked <type>. The next check is due in <time>."),
    COMMAND_CHECK_REMINDER("&eCheck <type> in <time>. Use /f check <command>."),
    COMMAND_CHECK_OVERDUE("&cYour <type> check is overdue. Use /f check <command>."),
    COMMAND_CHECKS_UNKNOWN("&cNo visible faction member matches that name."),
    COMMAND_ALERT_DESCRIPTION("&eSend a faction alert"),
    COMMAND_PANIC_DESCRIPTION("&eSend an emergency alert with your position"),
    COMMAND_ALERTS_DESCRIPTION("&eReceive faction alerts and review recent alerts"),
    COMMAND_ALERTS_SETTINGS_DESCRIPTION("&eChoose personal notifications and navigation"),
    COMMAND_RALLY_DESCRIPTION("&eView the faction rally point and receive location updates"),
    COMMAND_RALLY_SET_DESCRIPTION("&eSet the faction rally point"),
    COMMAND_RALLY_CLEAR_DESCRIPTION("&eClear the faction rally point"),
    COMMAND_PING_DESCRIPTION("&eShare a temporary location with your faction"),
    COMMAND_DEFENSE_DESCRIPTION("&eOpen the faction defense dashboard"),
    COMMAND_ALERT_INVALID("&cUse a configured #preset or plain text up to <limit> characters."),
    COMMAND_ALERT_COOLDOWN("&eYou can do that again in <time>."),
    COMMAND_ALERT_SENT("&aRequest accepted. Delivery depends on member settings and access."),
    COMMAND_ALERT_MESSAGE("&6[Alert] &e<player> &f<message>"),
    COMMAND_ALERT_TITLE("&6Faction alert"),
    COMMAND_PANIC_TITLE("&cEmergency!"),
    COMMAND_PANIC_MESSAGE("&c[Panic] &e<player> &fneeds help at <position>"),
    COMMAND_ALERT_RAID_MESSAGE("&c[Raid] &fYour faction is under attack!"),
    COMMAND_ALERT_RAID_TITLE("&cRaid started"),
    COMMAND_RALLY_MESSAGE("&a[Rally] &e<player> &fset a rally point at <position> &7(<time>)"),
    COMMAND_RALLY_CLEARED("&a[Rally] &e<player> &fcleared the rally point."),
    COMMAND_RALLY_EMPTY("&7No active rally point."),
    COMMAND_PING_MESSAGE("&b[Ping] &e<player> &fat <position> &7(<time>)"),
    COMMAND_RALLY_POSITION("<world> <x> <y> <z>"),
    COMMAND_RALLY_DIRECTION("<distance>m <direction>"),
    COMMAND_RALLY_OTHERWORLD("In <world>"),
    COMMAND_RALLY_VIEW("&a[Rally] &f<position> &7| <direction> | <time>"),
    COMMAND_RALLY_NAVIGATION("&a<kind> &f<direction> &7| <time>"),
    COMMAND_ROSTER_DESCRIPTION("&eFaction Roster Commands"),
    COMMAND_ROSTER_ADD_DESCRIPTION("&eAdd someone to your roster"),
    COMMAND_ROSTER_REMOVE_DESCRIPTION("&eRemove someone from your roster"),
    COMMAND_ROSTER_REMOVE_NOEXIST("&eThis player is not in your faction roster!"),
    COMMAND_ROSTER_REMOVE_REMOVED("&eYou have removed &3<player> &efrom the roster!"),
    COMMAND_ROSTER_REMOVE_COOLDOWN("&eYou must wait <time> to kick someone from your roster!"),
    COMMAND_ROSTER_REMOVE_SELFKICK("&eYou can not remove yourself from the roster!"),
    COMMAND_ROSTER_LIST_DESCRIPTION("&eList the players in the roster"),
    COMMAND_ROSTER_ADD_MAX("&cYour roster is maxed out!"),
    COMMAND_ROSTER_ADD_ALREADYROSTERED("&eThis player is already in your faction roster!"),
    COMMAND_ROSTER_ADD_ADDED("&eYou have added &3<player> &eto the roster!"),
    COMMAND_ROSTER_SET_RANK("&eYou have set &3<rank> &efor &3<player>&e to the roster"),

    /*
     * Alt Messages
     */
    COMMAND_ALTS_LIST_DESCRIPTION("&eList all alts in your faction"),
    COMMAND_ALTS_DESCRIPTION("&eFaction Alts Commands"),
    COMMAND_ALT_INVITE_DESCRIPTION("&eInvite Alts to your faction."),
    COMMAND_ALT_KICK_DESCRIPTION("&eKick alts from your faction"),
    COMMAND_ALT_KICK_NOTALT("&ePlayer is not an alt."),
    COMMAND_ALT_KICK_NOTMEMBER("&eThis player is not a member of your faction."),
    COMMAND_ALT_INVITE_INVITED_ALT("&3<player> &einvited &3<victim> &eto your &efaction as an alt."),
    COMMAND_ALT_OPEN_NOTIFICATION("&3<player> &ehas opened your faction to alts!"),
    COMMAND_ALT_OPEN_SELFNOTIFCATION("&eYou have opened your faction to alts!"),
    COMMAND_ALT_OPEN_DESCRIPTION("&eOpen your faction to alts"),
    COMMAND_ALT_CLOSE_NOTIFICATION("&3<player> &ehas closed your faction to alts!"),
    COMMAND_ALT_CLOSE_SELFNOTIFCATION("&eYou have closed your faction to alts!"),
    COMMAND_ALT_CLOSE_DESCRIPTION("&eClose your faction to alts"),
    COMMAND_ALT_JOIN_NOTOPEN("&eThis faction is not opened to alts!"),
    COMMAND_ALT_JOIN_DESCRIPTION("&eJoin a faction as an alt!"),
    COMMAND_ALT_REVOKE_NOTIFICATION("&eYou have revoked &3<player> &ealt invitation!"),
    COMMAND_ALT_REVOKE_DESCRIPTION("&eRevoke alt invites"),
    COMMAND_ALT_INVITELIST_DESCRIPTION("&eView alts that are currently invited"),

    /*
     * Ban Messages
     */
    COMMAND_BAN_DESCRIPTION("&eBan players from joining your Faction."),
    COMMAND_BAN_TARGET("&eYou were banned &efrom &b<faction>"),
    COMMAND_BAN_BANNED("&3<player> &ebanned &3<victim> &efrom your faction!"),
    COMMAND_BAN_SELF("&eYou may &cnot &eban yourself."),
    COMMAND_BAN_INSUFFICIENTRANK("&eYour rank is too low to &eban &3<player>"),
    COMMAND_BAN_ALREADYBANNED("&eThis player is already banned!"),

    COMMAND_BAN_LIST_DESCRIPTION("&eView a Faction's ban list"),
    COMMAND_BAN_LIST_HEADER("&eThere are &b<size> &ebans for &b<faction>"),
    COMMAND_BAN_LIST_ENTRY("&f<position>. &bVictim &f<victim> &8[&3<player> &8(&a<time>&8)&8]"),
    COMMAND_BAN_LIST_NOFACTION("&eYou are &cnot &ein a Faction."),
    COMMAND_BAN_LIST_INVALID("&eThe faction &b<faction> &edoes not exist"),

    COMMAND_UNBAN_DESCRIPTION("&eUnban someone from your Faction"),
    COMMAND_UNBAN_TARGET_IN_OTHER_FACTION("&3<player> &eis not in your faction!"),
    COMMAND_UNBAN_NOTBANNED("&3<player> &eis not banned."),
    COMMAND_UNBAN_UNBANNED("&3<player> &ehas &aunbanned &3<victim>."),
    COMMAND_UNBAN_PLAYER("&eYou were &aunbanned from &b<faction>"),

    /*
     * Admin Bypass Messages
     */
    COMMAND_BYPASS_ENABLE("&eYou have enabled &badmin&e bypass mode. You will be able to build or destroy anywhere."),
    COMMAND_BYPASS_ENABLELOG("&3<player> &ehas &aENABLED &eadmin bypass mode."),
    COMMAND_BYPASS_DISABLE("&eYou have disabled &badmin&e bypass mode."),
    COMMAND_BYPASS_DISABLELOG("&3<player> &ehas &cDISABLED&e admin bypass mode."),
    COMMAND_BYPASS_DESCRIPTION("&eEnable admin bypass mode"),

    /*
     * Chat Messages
     */
    COMMAND_CHAT_INVALIDMODE("&eUnrecognised chat mode. Please enter either &da&e, &af&e, &6m&e or &fp&e"),
    COMMAND_CHAT_DESCRIPTION("&eChange chat mode"),

    COMMAND_CHAT_INVALID_PLAYER("&eThis player is invalid!"),
    COMMAND_CHAT_IGNORE_DESCRIPTION("&eIgnore someone in your faction"),
    COMMAND_CHAT_IGNORE_ACTION("&eYou have ignored &3<player> &ein faction chat!"),
    COMMAND_CHAT_UNIGNORE_DESCRIPTION("&eUnignore someone in your faction"),
    COMMAND_CHAT_UNIGNORE_ACTION("&eYou have unignored &3<player> &ein faction chat!"),

    COMMAND_CHAT_MODE_PUBLIC("&eYou have now entered &fPublic &echat mode."),
    COMMAND_CHAT_MODE_ALLIANCE("&eYou have now entered &dAlliance &eonly chat mode."),
    COMMAND_CHAT_MODE_TRUCE("&eYou have now entered &5Truce &eonly chat mode."),
    COMMAND_CHAT_MODE_FACTION("&eYou have now entered &aFaction&e only chat mode."),
    COMMAND_CHAT_MODE_MOD("&eYou have now entered &dMod &eonly chat mode."),
    COMMAND_CHAT_MOD_ONLY("&eOnly &bMods &ecan talk through this chat mode."),

    COMMAND_CHATSPY_ENABLE("&eYou have &aenabled &echat spying mode."),
    COMMAND_CHATSPY_ENABLELOG(" has ENABLED chat spying mode."),
    COMMAND_CHATSPY_DISABLE("&eYou have &cdisabled &echat spying mode."),
    COMMAND_CHATSPY_DISABLELOG(" has DISABLED chat spying mode."),
    COMMAND_CHATSPY_DESCRIPTION("&eEnable admin chat spy mode"),

    COMMAND_TOGGLEALLIANCECHAT_DESCRIPTION("&eToggles whether or not you will see alliance chat"),
    COMMAND_TOGGLEALLIANCECHAT_IGNORE("&3Alliance chat is now ignored"),
    COMMAND_TOGGLEALLIANCECHAT_UNIGNORE("&3Alliance chat is no longer ignored"),

    CHAT_MOD("Mod"),
    CHAT_FACTION("Faction"),
    CHAT_ALLIANCE("Alliance"),
    CHAT_TRUCE("Truce"),
    CHAT_PUBLIC("Public"),

    /*
     * Claim Messages
     */
    COMMAND_CLAIM_AT_DESCRIPTION("&eClaim land at a specific coordinates"),

    COMMAND_CLAIM_AUTO_ENABLED("&eNow &bauto-claiming &eland for &b<faction>&e."),
    COMMAND_CLAIM_AUTO_DISABLED("&bAuto-claiming &eof land is now &cdisabled&e."),
    COMMAND_CLAIM_AUTO_OTHERFACTION("&eYou can &cnot &eclaim land for &b<faction>&e."),
    COMMAND_CLAIM_AUTO_DESCRIPTION("&eAuto-claim land as you walk around"),

    COMMAND_CLAIM_INVALIDRADIUS("&eIf you specify a &bradius&e, it must be at least &b1&e."),
    COMMAND_CLAIM_DENIED("&eYou do &cnot &ehave &bpermission &eto &bclaim &ethis faction's land"),
    COMMAND_CLAIM_DESCRIPTION("&eClaim land from where you are standing"),
    COMMAND_CLAIM_FINISH("&eYou have claimed &b<amount>x &eland for &b<faction>&e!"),

    COMMAND_CLAIM_LINE_DESCRIPTION("&eClaim land in a straight line."),
    COMMAND_CLAIM_LINE_ABOVEMAX("&eThe &bmaximum &elimit for claim line is &b<value>&e."),
    COMMAND_CLAIM_LINE_NOTVALID(
            "&b<direction> &eis &cnot &ea cardinal direction. You may use &bnorth&e, &beast&e, &bsouth &eor &bwest&e."
    ),

    COMMAND_WARUNCLAIMALL_DESCRIPTION("&eUnclaim all warzone land"),
    COMMAND_WARUNCLAIMALL_SUCCESS("&eYou &bunclaimed &eALL &cwarzone &eland."),

    COMMAND_SAFEUNCLAIMALL_DESCRIPTION("&eUnclaim all safezone land"),
    COMMAND_SAFEUNCLAIMALL_UNCLAIMED("&eYou &bunclaimed &eALL &6safezone &eland."),
    COMMAND_SAFEUNCLAIMALL_UNCLAIMEDLOG("&3<player> &eunclaimed all &6safezones&e."),

    COMMAND_UNCLAIM_SAFEZONE_SUCCESS("&6Safezone &ewas unclaimed."),
    COMMAND_UNCLAIM_SAFEZONE_NOPERM("&eThis is a &6safezone&e. You lack permissions to unclaim."),
    COMMAND_UNCLAIM_WARZONE_SUCCESS("&cWarzone &ewas unclaimed."),
    COMMAND_UNCLAIM_WARZONE_NOPERM("&eThis is a &cwarzone&e. You lack permissions to unclaim."),
    COMMAND_UNCLAIM_UNCLAIMED("&3<player> &eunclaimed some of your land."),
    COMMAND_UNCLAIM_UNCLAIMS("&eYou unclaimed this land."),
    COMMAND_UNCLAIM_WRONGFACTION("&eYou do &cnot &eown this land."),
    COMMAND_UNCLAIM_DESCRIPTION("&eUnclaim the land where you are standing"),
    COMMAND_UNCLAIM_FINISH("&eYou have unclaimed &b<amount>x &eland!"),

    COMMAND_UNCLAIMALL_UNCLAIMED("&3<player> &eunclaimed &bALL &eof your faction's land."),
    COMMAND_UNCLAIMALL_LOG("&3<player> &eunclaimed everything for the faction: &b<faction>"),
    COMMAND_UNCLAIMALL_DESCRIPTION("&eUnclaim all of your factions land"),
    COMMAND_UNCLAIMALL_NOLANDCLAIMED("&eYour faction doesn't have any land claimed!"),

    CLAIM_PROTECTED("&eThis land is protected."),
    CLAIM_DISABLED("&eSorry, this world has claiming disabled."),
    CLAIM_ALREADYOWN("&e%1$s already own this land."),
    CLAIM_MEMBERS("&eFactions must have at least %1$s members to claim land."),
    CLAIM_SAFEZONE("&eYou can not claim a Safe Zone."),
    CLAIM_WARZONE("&eYou can not claim a War Zone."),
    CLAIM_POWER("&eYou can't claim more land!You need more power!"),
    CLAIM_LIMIT("&eLimit reached. You can't claim more land!"),
    CLAIM_ALLY("&eYou can't claim land belonging to an ally or truce partner."),
    CLAIM_CONTIGIOUS(
            "&eYou can only claim additional land which is connected to your first claim or "
                    + "controlled by another faction!"
    ),
    CLAIM_FACTIONCONTIGUOUS("&eYou can only claim additional land which is connected to your first claim!"),
    CLAIM_THISISSPARTA("&e%1$s owns this land and is strong enough to keep it."),
    CLAIM_BORDER("&eYou must start claiming land at the border of the territory."),
    CLAIM_CLAIMED("&3<player> &eclaimed land for &b<faction> &efrom &b<claim-owner>"),
    CLAIM_OVERCLAIM_DISABLED("&eOver claiming is disabled on this server."),
    CLAIM_TOOCLOSETOOTHERFACTION("&eYour claim is too close to another Faction. Buffer required is &b<size>"),
    CLAIM_OUTSIDEWORLDBORDER("&eYour claim is outside the border."),
    CLAIM_OUTSIDEBORDERBUFFER("&eYour claim is outside the border. &b<size> &echunks away world edge required."),
    CLAIM_CLICK_TO_CLAIM("&eClick to try to claim &8(&b<x>&e, &b<z>&8)"),
    CLAIM_MAP_OUTSIDEBORDER("&eThis claim is outside the &bworldborder&e!"),
    CLAIM_YOUAREHERE("You are here"),
    CLAIM_BASEREGION_OTHER("This is <faction> base region"),
    CLAIM_BASEREGION_SELF("This is your base region"),

    /*
     * Config Control Message
     */
    COMMAND_CONFIG_NOEXIST("&c&l[!]&e No configuration setting \"&c<field>&e\" exists."),
    COMMAND_CONFIG_SET_TRUE("\" option set to true (enabled)."),
    COMMAND_CONFIG_SET_FALSE("\" option set to false (disabled)."),
    COMMAND_CONFIG_OPTIONSET("\" option set to "),
    COMMAND_CONFIG_COLOURSET("\" color option set to \""),
    COMMAND_CONFIG_INTREQUIRED("Cannot set \"<field>\": An integer (whole number) value required."),
    COMMAND_CONFIG_LONGREQUIRED("Cannot set \"<field>\": A long integer (whole number) value required."),
    COMMAND_CONFIG_DOUBLEREQUIRED("Cannot set \"<field>\": A double (numeric) value required."),
    COMMAND_CONFIG_FLOATREQUIRED("Cannot set \"<field>\": A float (numeric) value required."),
    COMMAND_CONFIG_INVALID_COLOUR("Cannot set \"<field>\": \"<value>\" is not a valid color."),
    COMMAND_CONFIG_INVALID_COLLECTION(
            "\"<field>\" is not a data collection type which can be modified with this command."
    ),
    COMMAND_CONFIG_INVALID_MATERIAL("Cannot change \"<field>\" set: \"<value>\" is not a valid material."),
    COMMAND_CONFIG_INVALID_TYPESET("\"<field>\" is not a data type set which can be modified with this command."),
    COMMAND_CONFIG_MATERIAL_ADDED("\"<field>\" set: Material \"<value>\" added."),
    COMMAND_CONFIG_MATERIAL_REMOVED("\"<field>\" set: Material \"<value>\" removed."),
    COMMAND_CONFIG_SET_ADDED("\"<field>\" set: \"<value>\" added."),
    COMMAND_CONFIG_SET_REMOVED("\"<field>\" set: \"<value>\" removed."),
    COMMAND_CONFIG_ERROR_SETTING("Error setting configuration setting \"<field>\" to \"<value>\"."),
    COMMAND_CONFIG_ERROR_MATCHING(
            "Configuration setting \"<field>\" couldn't be matched, though it should be... please report this error."
    ),
    COMMAND_CONFIG_ERROR_TYPE("'<field>' is of type '<value>', which cannot be modified with this command."),
    COMMAND_CONFIG_DESCRIPTION("&echange a conf.json setting"),

//    COMMAND_CONVERT_BACKEND_RUNNING("&c&l[!]&e Already running that backend."),
//    COMMAND_CONVERT_BACKEND_INVALID("&c&l[!]&e Invalid backend"),
//    COMMAND_CONVERT_DESCRIPTION("Convert the plugin backend"),

    /*
     * Coord Messages
     */
    COMMAND_COORDS_MESSAGE("&3<player>'s &ecoords are &b<x>&e, &b<y>&e, &b<z>&e in &b<world>"),
    COMMAND_COORDS_DESCRIPTION("&eBroadcast your coords to your faction"),

    /*
     * Create Messages
     */
    COMMAND_CREATE_MUSTLEAVE("&eYou must &bleave &eyour current faction first."),
    COMMAND_CREATE_INUSE("&eThat tag is &balready &ein use."),
    COMMAND_CREATE_ERROR("&eThere was an &binternal error &ewhile trying to create your faction. Please try again."),
    COMMAND_CREATE_CREATED("&3<player> &ecreated a new faction &b<faction>"),
    COMMAND_CREATE_YOUSHOULD("&eYou should now: &b<usage>"),
    COMMAND_CREATE_DESCRIPTION("&eCreate a new faction"),

    /*
     * Invite Messages
     */
    COMMAND_DEINVITE_CANDEINVITE("&ePlayers you can &bdeinvite:&r "),
    COMMAND_DEINVITE_CLICKTODEINVITE("&eClick to &crevoke &einvite for &3<player>"),
    COMMAND_DEINVITE_ALREADYMEMBER("&3<player> &eis already a member of &b<faction>"),
    COMMAND_DEINVITE_MIGHTWANT("&eYou might want to: &b<usage>"),
    COMMAND_DEINVITE_REVOKED("&3<player> &crevoked &eyour invitation to &b<faction>&e."),
    COMMAND_DEINVITE_REVOKES("&3<player> &crevoked &3<victim>'s &einvitation."),
    COMMAND_DEINVITE_DESCRIPTION("&eRemove a pending invitation"),

    COMMAND_INVITE_LIST_DESCRIPTION("&eView your invite lists"),
    COMMAND_INVITE_CLICKTOJOIN("Click to join!"),
    COMMAND_INVITE_INVITEDYOU(" &bhas invited you to join "),
    COMMAND_INVITE_INVITED("&3<player> &einvited &3<victim> &eto your faction."),
    COMMAND_INVITE_ALREADYMEMBER("&3<player> &eis already a member of &b<faction>"),
    COMMAND_INVITE_ALREADYINVITED("&3<player> &ehas already been invited"),
    COMMAND_INVITE_DESCRIPTION("&eInvite a player to your faction"),
    COMMAND_INVITE_BANNED("&3<player> &eis &cbanned &efrom your faction"),
    COMMAND_INVITE_NOINROSTER("&eThis player is not in your roster!"),

    /*
     * Warp Messages
     */
    COMMAND_DELFWARP_DELETED("&eDeleted warp &b<warp>"),
    COMMAND_DELFWARP_INVALID("&eCould &cnot &efind warp &b<warp>"),
    COMMAND_DELFWARP_DESCRIPTION("&eDelete a faction warp"),

    COMMAND_FWARP_COMMANDFORMAT("&b/f warp <warpname> &3[password]"),
    COMMAND_FWARP_WARPED("&eWarped to &b<name>"),
    COMMAND_FWARP_INVALID_WARP("&eCould &cnot &efind warp &b<name>"),
    COMMAND_FWARP_TOWARP("to warp"),
    COMMAND_FWARP_FORWARPING("for warping"),
    COMMAND_FWARP_DESCRIPTION("&eTeleport to a faction warp"),
    COMMAND_FWARP_INVALID_PASSWORD("&cInvalid password!"),
    COMMAND_FWARP_REFUND_FAILED("&cWarp refund failed. Please contact a server administrator."),
    COMMAND_FWARP_PASSWORD_REQUIRED("&eWarp Password:&r"),
    COMMAND_FWARP_PASSWORD_TIMEOUT("&eWarp password &ccanceled"),

    COMMAND_SETFWARP_NOTCLAIMED("&eYou can only set warps in your faction territory."),
    COMMAND_SETFWARP_LIMIT("&eYour faction already has the &bmax &eamount of warps set &8(&b<max>&8)&e."),
    COMMAND_SETFWARP_SET("&eSet warp &b<warp> &eand password &b<password> &eto your location."),
    COMMAND_SETFWARP_DESCRIPTION("&eSet a faction warp"),

    /*
     * Description Messages
     */
    COMMAND_DESCRIPTION_CHANGES("&eYou have changed the &bdescription &efor &b<faction> &eto:"),
    COMMAND_DESCRIPTION_CHANGED("&eThe faction &b<faction> &echanged their &bdescription &eto:"),
    COMMAND_DESCRIPTION_DESCRIPTION("&eChange the faction description"),

    /*
     * Disband Messages
     */
    COMMAND_DISBAND_IMMUTABLE("&eYou can &cnot &bdisband &2Wilderness&e, &eSafeZone &eor &4WarZone."),
    COMMAND_DISBAND_MARKEDPERMANENT("&eThis faction is designated as &bpermanent&e, so you cannot &bdisband &eit."),
    COMMAND_DISBAND_BROADCAST_YOURS("&3<player> &edisbanded your &bfaction."),
    COMMAND_DISBAND_BROADCAST_NOTYOURS("&3<player> &edisbanded the faction &b<faction>&e."),
    COMMAND_DISBAND_PLAYER("&eYou have disbanded your &bfaction"),
    COMMAND_DISBAND_CONFIRM("&eType &b/f disband &eagain within &b10 &eseconds to &bdisband&e."),
    COMMAND_DISBAND_DESCRIPTION("&eDisband a faction"),
    COMMAND_DISBAND_NOT_LEADER("&eYou must be the leader of a faction to disband it."),

    /*
     * Fly Messages
     */
    COMMAND_FLY_DISABLED("&eSorry, Faction flight is &cdisabled &eon this server"),
    COMMAND_FLY_DESCRIPTION("&eEnter or leave Faction flight mode"),
    COMMAND_FLY_CHANGE("&eFaction flight has &b<status>"),
    COMMAND_FLY_COOLDOWN("&eYou will &cnot &etake fall damage for &b<amount> &eseconds"),
    COMMAND_FLY_DAMAGE("&eFaction flight &cdisabled &edue to entering &bcombat"),
    COMMAND_FLY_NO_ACCESS("&eCan &cnot &efly in territory of &b<faction>"),
    COMMAND_FLY_ENEMY_NEAR("&eFlight has been &cdisabled &ebecause an enemy is nearby"),
    COMMAND_FLY_NO_EPEARL("&eYou can &cnot &ethrow enderpearls while flying!"),

    /*
     * Focus Messages
     */
    COMMAND_FOCUS_SAMEFACTION("&eYou may not &bfocus &eplayers in your faction!"),
    COMMAND_FOCUS_FOCUSING("&eYour faction is now focusing on &3<player>"),
    COMMAND_FOCUS_NO_LONGER("&eYour faction is no longer focusing on &3<player>"),
    COMMAND_FOCUS_DESCRIPTION("&eFocus a Specific Player"),

    /*
     * Inspect Messages
     */
    COMMAND_INSPECT_DISABLED_MSG("&eInspect mode is now &cdisabled&e."),
    COMMAND_INSPECT_DISABLED_NOFAC("&eInspect mode is now &cdisabled, &ebecause you do not have a faction!"),
    COMMAND_INSPECT_ENABLED("&eInspect mode is now &aEnabled."),
    COMMAND_INSPECT_HEADER("&c&m---&eInspect Data&c&m---&c//&ex:{x},y:{y},z:{z}"),
    COMMAND_INSPECT_ROW("&b{time} &e// &b{action} &e// &3{player} &e// &b{block-type}"),
    COMMAND_INSPECT_NODATA("&eNo Data was found!"),
    COMMAND_INSPECT_NOTINCLAIM("&cYou can only inspect in your claims!"),
    COMMAND_INSPECT_BYPASS("&eInspecting in &bbypass &emode"),
    COMMAND_INSPECT_DESCRIPTION("&eInspect blocks!"),

    /*
     * Join Messages
     */
    COMMAND_JOIN_CANNOTFORCE("&eYou do &cnot &ehave permission to move other players into a faction."),
    COMMAND_JOIN_SYSTEMFACTION("&ePlayers may only join &bnormal &efactions. This is a &bsystem &efaction."),
    COMMAND_JOIN_ALREADYMEMBER("&3<player> &e<status> already a member of &b<faction>"),
    COMMAND_JOIN_ATLIMIT(
            "&eThe faction &b<faction> &eis at the limit of &b<limit> &emembers, so "
                    + "&3<player> &ecan &cnot &ecurrently join."
    ),
    COMMAND_JOIN_INOTHERFACTION("&3<player> &emust leave <status> current faction first."),
    COMMAND_JOIN_NEGATIVEPOWER("&3<player> &ecan &cnot &ejoin a faction with a &bnegative &epower level."),
    COMMAND_JOIN_REQUIRESINVITATION("&eThis faction requires an invitation."),
    COMMAND_JOIN_ATTEMPTEDJOIN("&3<player> &etried to join your faction."),
    COMMAND_JOIN_SUCCESS("&3<player> &asuccessfully &ejoined &b<faction>&e."),
    COMMAND_JOIN_MOVED("&3<player> &emoved you into the faction &b<faction>&e."),
    COMMAND_JOIN_JOINED("&3<player> &ejoined your faction."),
    COMMAND_JOIN_JOINEDLOG("&c&l[!]&e &c%1$s&e joined the faction&c %2$s."),
    COMMAND_JOIN_MOVEDLOG("&c&l[!]&e &c%1$s &emoved the player&c %2$s &einto the faction&c %3$s&e."),
    COMMAND_JOIN_DESCRIPTION("&eJoin a faction"),
    COMMAND_JOIN_BANNED("&eYou are &cbanned &efrom &b<faction>."),
    COMMAND_JOIN_NOTINROSTER("&eYou are not in the faction roster!"),
    COMMAND_JOIN_NO_OPEN_SLOTS("&eYou do not have any open slots in your faction for a automated roster join!"),

    /*
     * Kick Messages
     */
    COMMAND_KICK_CANDIDATES("&ePlayers you can kick: "),
    COMMAND_KICK_CLICKTOKICK("Click to kick "),
    COMMAND_KICK_SELF("&eYou can &cnot &ekick yourself."),
    COMMAND_KICK_NONE("&eThat player is &cnot &ein a faction."),
    COMMAND_KICK_NOTMEMBER("&3<player> &eis not a member of &b<faction>"),
    COMMAND_KICK_INSUFFICIENTRANK("&eYour rank is too low to kick this player."),
    COMMAND_KICK_NEGATIVEPOWER("&eYou can &cnot &ekick that member until their power is &bpositive&e."),
    COMMAND_KICK_FACTION("&3<player> &ekicked &3<victim> &efrom the faction!"), //message given to faction members
    COMMAND_KICK_KICKS("&eYou kicked &3<player> &efrom the faction &b<faction>&e!"), //kicker perspective
    COMMAND_KICK_KICKED("&3<player> &ekicked you from &b<faction>&e!"), //kicked player perspective
    COMMAND_KICK_DESCRIPTION("&eKick a player from the faction"),

    /*
     * List Messages
     */
    COMMAND_LIST_DESCRIPTION("&eSee a list of the factions"),

    /*
     * Lock Messages
     */
    COMMAND_LOCK_LOCKED("&eFactions is now &clocked"),
    COMMAND_LOCK_UNLOCKED("&eFactions in now &aunlocked"),
    COMMAND_LOCK_DESCRIPTION("&eLock all write stuff. Apparently."),

    /*
     * Settings Messages
     */
    COMMAND_SETTINGS_DESCRIPTION("&eControl your player settings"),
    COMMAND_SETTINGS_CHANGED("&eYou have toggled &e<setting>&e &e(<status>&e)"),

    COMMAND_TERRITORYTITLES_DESCRIPTION("&eToggle territory titles"),
    COMMAND_TERRITORYTITLES_TOGGLE("&eYou have set territory tittles notifications to &b<status>"),

    COMMAND_LOGINS_TOGGLE("&eSet login & logout notifications for Faction members to: &b<status>"),
    COMMAND_LOGINS_DESCRIPTION("&eToggle login & logout notifications"),

    COMMAND_SPAWNERS_TOGGLE("&eSet spawners break & place notifications to: &b<status>"),
    COMMAND_SPAWNERS_DESCRIPTION("&eToggle spawner break & logout notifications."),
    GENERIC_SPAWNER_NOTIFICATION("&3<player> &b<action> &ea &b<type> &espawner at X:&b<x>, &eY:&b<y>, &eZ:&b<z>"),


    /*
     * SPAWNER LOCK MESSAGES
     */
    COMMAND_SPAWNERLOCK_DESCRIPTION("&eDisable / Enabled factions being able to place spawners."),
    COMMAND_SPAWNERLOCK_SELF_ENABLE("&eYou have enabled spawner lock!"),
    COMMAND_SPAWNERLOCK_SELF_DISABLE("&eYou have disabled spawner lock!"),
    COMMAND_SPAWNERLOCK_ALL_ENABLE("&3<player> &ehas &aenabled &espawner lock!"),
    COMMAND_SPAWNERLOCK_ALL_DISABLE("&3<player> &ehas &cdisabled &espawner lock, You can now place spawners!"),
    COMMAND_SPAWNERLOCK_NOTIFICATION("&eYou are &cnot &eallowed to place spawners as it is locked!"),

    /*
     * Power Messages
     */
    COMMAND_POWER_LOW_HEADER("&6_________.[ &2Players with power under <maxpower> &6]._________"),
    COMMAND_POWER_LOW_FORMAT("&3<player> &8(&b<power>&8/&3<max>&8)"),
    COMMAND_POWER_LOW_DESCRIPTION("&eShows a list of players in your faction with lower power levels"),
    COMMAND_POWER_MODIFY_ADDED("&eAdded &b<value> &epower to &3<player>&e. New total rounded power: &b<power>"),
    COMMAND_POWER_MODIFY_DESCRIPTION("&eModify the power of a faction/player"),
    COMMAND_POWER_PERMANENT_DESCRIPTION("&eToggle permanent faction power option"),
    COMMAND_POWER_PERMANENT_GRANT("added &bpermanentpower &estatus to"),
    COMMAND_POWER_PERMANENT_REVOKE("removed &bpermanentpower &estatus from"),
    COMMAND_POWER_PERMANENT_SUCCESS("&eYou <change> &b<faction>."),
    COMMAND_POWER_PERMANENT_FACTION("&3<player> <change> &eyour faction"),
    COMMAND_POWER_POWER("&3<player> » &bPower &e/ &3Maxpower &a » &b<power> &e/&3<max> &e<boost>"),
    COMMAND_POWER_BONUS(" (bonus: "),
    COMMAND_POWER_PENALTY(" (penalty: "),
    COMMAND_POWER_DESCRIPTION("&eShow player power info"),
    COMMAND_POWER_BOOST_HELP_1(
            "&eYou must specify \"plugin\" or \"player\" to target a player or \"f\" or "
                    + "\"faction\" to target a faction."
    ),
    COMMAND_POWER_BOOST_HELP_2("ex. /f powerboost plugin SomePlayer 0.5  -or-  /f powerboost f SomeFaction -5"),
    COMMAND_POWER_BOOST_INVALIDNUM("&eYou must specify a valid numeric value for the power bonus/penalty amount."),
    COMMAND_POWER_BOOST_PLAYER("Player \"<player>\""),
    COMMAND_POWER_BOOST_FACTION("Faction \"<faction>\""),
    COMMAND_POWER_BOOST_BOOST("&3<player> &enow has a power bonus/penalty of &b<power> &eto min and max power levels."),
    COMMAND_POWER_BOOST_BOOSTLOG("%1$s has set the power bonus/penalty for %2$s to %3$d."),
    COMMAND_POWER_BOOST_DESCRIPTION("&eApply permanent power bonus/penalty to specified player or faction"),

    PLAYER_POWER_NOLOSS_WORLD("&eYou didn't lose any power due to the world you died in."),
    PLAYER_POWER_NOLOSS_WILDERNESS("&eYou didn't lose any power since you were in the &awilderness."),
    PLAYER_POWER_NOLOSS_WARZONE("&eYou didn't lose any power since you were in a &cwarzone."),
    PLAYER_POWER_LOSS_WARZONE(
            "&eThe world you are in has power loss normally disabled, but you still lost power "
                    + "since you were in a war zone. Your power is now &b<power> &e/ &3<max>"
    ),
    PLAYER_POWER_NOW("&eYour power is now &b<power> &e/ &3<max>"),

    /*
     * Map Messages
     */
    COMMAND_MAP_DESCRIPTION("&eShow the territory map, and set optional auto update"),
    COMMAND_MAP_HEIGHT_DESCRIPTION("&eUpdate the lines that /f map sends"),
    COMMAND_MAP_HEIGHT_SET("&eSet /f map lines to &b<height>"),
    COMMAND_MAP_HEIGHT_CURRENT("&eCurrent map-height: &b<height>"),

    /*
     * Mod Role Messages
     */
    COMMAND_MOD_CANDIDATES("&ePlayers you can promote: "),
    COMMAND_MOD_CLICKTOPROMOTE("Click to promote "),
    COMMAND_MOD_NOTMEMBER("&3<player> &eis not a member in your faction."),
    COMMAND_MOD_NOTADMIN("&eYou are &cnot &ethe faction admin."),
    COMMAND_MOD_SELF("&eThe target player must &cnot &ebe yourself."),
    COMMAND_MOD_TARGETISADMIN("&eThe target player is a faction admin. Demote them first."),
    COMMAND_MOD_REVOKES("&eYou have &cremoved &emoderator status from &3<player>."),
    COMMAND_MOD_REVOKED("&3<player> &eis &cno &elonger moderator in your faction."),
    COMMAND_MOD_PROMOTES("&3<player> &ewas &apromoted &eto moderator in your faction."),
    COMMAND_MOD_PROMOTED("&eYou have &apromoted &3<player> &eto moderator."),
    COMMAND_MOD_DESCRIPTION("&eGive or revoke moderator rights"),

    /*
     * CoLeader Role Messages
     */
    COMMAND_COLEADER_CANDIDATES("&ePlayers you can promote: "),
    COMMAND_COLEADER_NOTADMIN("&eYou are &cnot &ethe faction admin."),
    COMMAND_COLEADER_SELF("&eThe target player must &cnot &ebe yourself."),
    COMMAND_COLEADER_TARGETISADMIN("&eThe target player is a faction admin. Demote them first."),
    COMMAND_COLEADER_REVOKES("&eYou have &cremoved &bcoleader &estatus from &3<player>&e."),
    COMMAND_COLEADER_REVOKED("&3<player> &eis no longer &bcoleader &ein your faction."),
    COMMAND_COLEADER_PROMOTES("&3<player> &ewas promoted to &bcoleader &ein your faction."),
    COMMAND_COLEADER_PROMOTED("&eYou have &apromoted &3<player> to &bcoleader."),
    COMMAND_COLEADER_DESCRIPTION("&eGive or revoke coleader rights"),

    /*
     * Open Messages
     */
    COMMAND_OPEN_OPEN("&aopen"),
    COMMAND_OPEN_CLOSED("&cclosed"),
    COMMAND_OPEN_CHANGES("&3<player> &echanged the faction to &b<status>&e."),
    COMMAND_OPEN_CHANGED("&eThe faction &b<faction> &eis now &b<status>"),
    COMMAND_OPEN_DESCRIPTION("&eSwitch if invitation is required to join"),

    /*
     * Owner Messages
     */
    COMMAND_OWNER_DISABLED("&eSorry, but owned areas are &cdisabled &eon this server."),
    COMMAND_OWNER_LIMIT("&eSorry, but you have reached the server's limit of &b<limit> &eowned areas per faction."),
    COMMAND_OWNER_WRONGFACTION(
            "&eThis land is &cnot &eclaimed by your faction, so you can &cnot &eset ownership of it."
    ),
    COMMAND_OWNER_NOTCLAIMED("&eThis land is &cnot &eclaimed by a faction. Ownership is &cnot &epossible."),
    COMMAND_OWNER_NOTMEMBER("&3<player> &eis &cnot &ea member of this faction."),
    COMMAND_OWNER_CLEARED("&eYou have cleared ownership for this claimed area."),
    COMMAND_OWNER_REMOVED("&eYou have &cremoved &eownership of this claimed land from &3<player>&e."),
    COMMAND_OWNER_ADDED("&eYou have added &3<player> &eto the owner list for this claimed land."),
    COMMAND_OWNER_DESCRIPTION("&eSet ownership of claimed land"),

    COMMAND_OWNER_LIST_DISABLED("&eSorry, but owned areas are &cdisabled &eon this server."),//dup->
    COMMAND_OWNER_LIST_WRONGFACTION("&eThis land is &cnot &eclaimed by your faction."),//eq
    COMMAND_OWNER_LIST_NOTCLAIMED("&eThis land is not claimed by any faction, thus no owners."),//eq
    COMMAND_OWNER_LIST_NONE("&eNo owners are set here; everyone in the faction has access."),
    COMMAND_OWNER_LIST_OWNERS("&eCurrent owner(s) of this land: <owners>"),
    COMMAND_OWNER_LIST_DESCRIPTION("&eList owner(s) of this claimed land"),

    /*
     * Particle Messages
     */
    COMMAND_PARTICLE_DESCRIPTION("&eSelect the particle for your player"),

    /*
     * Media Messages
     */
    COMMAND_MEDIA_DISCORD_SET_DESCRIPTION("&eLink your discord to your faction!"),
    COMMAND_MEDIA_DISCORD_SET_SUCCESSFUL("&eYou have your discord link &8(&b<link>&8) &eto your faction!"),
    COMMAND_MEDIA_DISCORD_SEE_FACTION_NOFACTION("&b<faction> &eis not a faction!"),

    COMMAND_MEDIA_DISCORD_SEE_DESCRIPTION("&eView the discord link of a faction!"),
    COMMAND_MEDIA_DISCORD_SEE_FACTION_NOTSET("&b<faction>'s &ediscord has not yet been set!"),
    COMMAND_MEDIA_DISCORD_SEE_FACTION_DISCORD("&b<faction>'s &efaction has their discord set to &8(&b<link>&8)&e."),

    COMMAND_MEDIA_PAYPAL_SET_DESCRIPTION("&eSet the email of your faction to claim rewards."),
    COMMAND_MEDIA_PAYPAL_SET_CREATED("&eMake sure to type &b/f setpaypal <email>&e."),
    COMMAND_MEDIA_PAYPAL_SET_SUCCESSFUL("&eSuccessfully set your factions email &8(&b<paypal>&8)&e."),

    COMMAND_MEDIA_PAYPAL_SEE_DESCRIPTION("&eView a specific factions paypal email"),
    COMMAND_MEDIA_PAYPAL_SEE_FACTION_PAYPAL("&b<faction>'s &efaction has their paypal set to &8(&b<paypal>&8)&e."),
    COMMAND_MEDIA_PAYPAL_SEE_FACTION_NOTSET("&b<faction>'s &epaypal has not yet been set!"),
    COMMAND_MEDIA_PAYPAL_SEE_FACTION_NOFACTION("&b<faction> &eis not a faction!"),

    /*
     * Permission Messages
     */
    COMMAND_PERM_DESCRIPTION("&eEdit or list your Faction's permissions."),
    COMMAND_PERM_SET("&eSet permission &b<permission> &eto &b<status> &efor relation &b<relation>"),

    /*
     * Permanent Messages
     */
    COMMAND_PERMANENT_DESCRIPTION("&eToggles a permanent faction option"),
    COMMAND_PERMANENT_GRANT("&badded &epermanent&e status to"),
    COMMAND_PERMANENT_REVOKE("&bremoved &epermanent &estatus from"),
    COMMAND_PERMANENT_YOURS("&3<player> &ehas <change> &eyour faction"),
    COMMAND_PERMANENT_OTHER("&3<player> &ehas <change> &ethe faction &b<faction>&e."),
    COMMAND_PROMOTE_TARGET("&eYou have been &b<action> &eto &b<role>"),
    COMMAND_PROMOTE_SUCCESS("&eYou successfully &b<action> &3<player> &eto &b<role>"),
    COMMAND_PROMOTE_PROMOTED("&apromoted"),
    COMMAND_PROMOTE_DEMOTED("&cdemoted"),

    /*
     * Promote Messages
     */
    COMMAND_PROMOTE_DESCRIPTION("&epromote or demote players"),
    COMMAND_PROMOTE_WRONGFACTION("&3<player> &eis &cnot &epart of your faction."),
    COMMAND_PROMOTE_NOTTHATPLAYER("&cThat player can not be promoted."),
    COMMAND_PROMOTE_NOT_ALLOWED("&cYou can not promote to the same rank as yourself!"),
    COMMAND_PROMOTE_NOTSELF("&eYou cannot manage your own rank."),
    COMMAND_PROMOTE_NOT_SAME("&eYou cannot promote to the same rank as yourself!"),

    /*
     * Roles
     */
    COMMAND_SETDEFAULTROLE_DESCRIPTION("&eSet your faction's default role."),
    COMMAND_SETDEFAULTROLE_NOTTHATROLE("&eYou can &cnot &eset the default to admin."),
    COMMAND_SETDEFAULTROLE_SUCCESS("&eSet default role of your faction to &b<role>"),
    COMMAND_SETDEFAULTROLE_INVALIDROLE("&eCould &cnot &efind matching role for &b<role>"),

    ROLE_LEADER("Leader"),
    ROLE_COLEADER("Coleader"),
    ROLE_MODERATOR("Moderator"),
    ROLE_NORMAL("Member"),
    ROLE_RECRUIT("Recruit"),

    /*
     * Reserve Messages
     */
    COMMAND_RESERVE_ADD("&eYou have reserved the faction &b<faction> &efor the player &3<player>"),
    COMMAND_RESERVE_RESERVED("&eYou can &cnot &ecreate this faction with this name, it is reserved"),
    COMMAND_RESERVE_ALREADYRESERVED("&eThe faction &b<faction> &eis already reserved"),
    COMMAND_RESERVE_DESCRIPTION("&eReserve a faction for specific a player"),

    /*
     * Relation Messages
     */
    COMMAND_RELATIONS_ALLTHENOPE("&eNope! You can &cnot."),
    COMMAND_RELATIONS_MORENOPE("&eNope! You can &cnot &edeclare a relation to yourself"),
    COMMAND_RELATIONS_ALREADYINRELATIONSHIP("&&eYou already have that relation wish set with &b<faction>."),
    COMMAND_RELATIONS_MUTUAL("&eYour faction is now &b<relation> &eto &b<faction>"),
    COMMAND_RELATIONS_DESCRIPTION("&eSet relation wish to another faction"),
    COMMAND_RELATIONS_EXCEEDS_ME("&eFailed to set relation wish. You can only have &3<max> &b<relation>."),
    COMMAND_RELATIONS_EXCEEDS_THEY("&eFailed to set relation wish. They can only have &3<max> &b<relation>."),

    COMMAND_RELATIONS_PROPOSAL_1("&b<faction> &ewishes to be your &b<relation>"),
    COMMAND_RELATIONS_PROPOSAL_2("&eType &b/<command> <relation> <faction> &eto accept."),
    COMMAND_RELATIONS_PROPOSAL_SENT("&b<faction> &ewere informed that you wish to be &b<relation>"),

    /*
     * System Messages
     */
    COMMAND_RELOAD_TIME("&eReloaded all configuration files from disk, took &b<time> &ems."),
    COMMAND_RELOAD_DESCRIPTION("&eReload data file(s) from disk"),

    COMMAND_SAVEALL_SUCCESS("&eFactions saved to disk!"),
    COMMAND_SAVEALL_DESCRIPTION("&eSave all data to disk"),

    COMMAND_VERSION_NAME("<plugin-name>"),
    COMMAND_VERSION_VERSION("&6Atlas Factions Community Edition"),
    COMMAND_VERSION_DESCRIPTION("&eShow faction information"),

    COMMAND_HEALTH_HEADER("&8&m--------&r &6AtlasFactions Health &8&m--------"),
    COMMAND_HEALTH_SECTION("&6<section>"),
    COMMAND_HEALTH_ENTRY("<severity><label>: &f<value>"),
    COMMAND_HEALTH_FAILED("&cThe health report could not be generated. Check the server log."),
    COMMAND_HEALTH_DESCRIPTION("&eShow administrator runtime diagnostics"),

    NOPAGES("&cSorry, No Pages available."),
    INVALIDPAGE("&cInvalid page, Must be between &b1 &eand &b<max>"),
    DATE_FORMAT("date-format", "MM/d/yy h:ma"), // 3/31/15 07:49AM

    /*
     * VAULT MESSAGES
     */
    COMMAND_VAULT_DESCRIPTION("&eControl your factions vault"),

    COMMAND_VAULT_EXP_DESCRIPTION_DEPOSIT("&eDeposit exp to your vault"),
    COMMAND_VAULT_EXP_DESCRIPTION_ADMIN_DEPOSIT("&eManually Deposit exp to your vault"),
    COMMAND_VAULT_EXP_DESCRIPTION_WITHDRAW("&eWithdraw exp to your vault"),
    COMMAND_VAULT_EXP_DESCRIPTION_BALANCE("&eView the exp in your vault"),
    COMMAND_VAULT_EXP_NOT_ENOUGH("&cYou don't have any EXP to take out."),
    COMMAND_VAULT_EXP_DEPOSIT("&aYou have deposited <amount> EXP."),
    COMMAND_VAULT_EXP_WITHDRAW("&eYou have withdrew <amount> EXP."),
    COMMAND_VAULT_EXP_DESCRIPTION_ADMIN_WITHDRAW("&eManually withdraw exp to your vault"),
    COMMAND_VAULT_EXP_BALANCE("&eYou have <amount> EXP in the faction bank!"),

    COMMAND_VAULT_MONEY_DESCRIPTION_DEPOSIT("&eDeposit money to your vault"),
    COMMAND_VAULT_MONEY_DESCRIPTION_WITHDRAW("&eWithdraw money to your vault"),
    COMMAND_VAULT_MONEY_DESCRIPTION_BALANCE("&eView the money in your vault"),
    COMMAND_VAULT_MONEY_FAILED("&cThe economy provider could not complete the transfer."),
    COMMAND_VAULT_TNT_INVENTORY_FULL("&cThere is no room for TNT in your inventory."),
    COMMAND_VAULT_MONEY_NOT_ENOUGH("&cYou do not have any money."),
    COMMAND_VAULT_MONEY_DEPOSIT("&aYou have deposited $<amount> to your vault!"),
    COMMAND_VAULT_MONEY_WITHDRAW_AMOUNT("&eYou have withdrew $<amount> money."),
    COMMAND_VAULT_MONEY_BALANCE("&eYou have $<amount> in the faction bank!"),

    COMMAND_VAULT_TNT_UNFILLED("&eUnfilled &c<tnt>x &eTNT (Dispenser <dispenser>)"),
    COMMAND_VAULT_TNT_FILLED("&eFilled &c<tnt>x &eTNT (Dispenser <dispenser>)"),
    COMMAND_VAULT_TNT_FILL_DESCRIPTION("&eFill tnt into dispensers around you"),
    COMMAND_VAULT_TNT_DESCRIPTION_DEPOSIT("&eDeposit exp to your vault"),
    COMMAND_VAULT_TNT_DESCRIPTION_WITHDRAW("&eWithdraw exp to your vault"),
    COMMAND_VAULT_TNT_DESCRIPTION_BALANCE("&eView the exp in your vault"),
    COMMAND_VAULT_TNT_NOT_ENOUGH("&cYou do not have any TNT."),
    COMMAND_VAULT_TNT_FULL("&cThe tnt vault is at max capacity!"),
    COMMAND_VAULT_TNT_INVENTORY_EMPTY("&cYou do not have any x<amount> tnt in your inventory!"),
    COMMAND_VAULT_TNT_WITHDRAW("&eYou have withdrew <amount> TNT."),
    COMMAND_VAULT_TNT_DEPOSIT("&aYou have deposited <amount> TNT &eto your vault!"),
    COMMAND_VAULT_TNT_BALANCE("&eYou have <amount> TNT in the faction bank!"),

    /*
     * GRACE MESSAGES
     */
    COMMAND_GRACE_SELF_ENABLE("&eYou have &aenabled &egrace period"),
    COMMAND_GRACE_SELF_DISABLE("&eYou have &cdisabled &egrace period"),
    COMMAND_GRACE_ALL_ENABLE("&3<player> &ehas &aenabled &egrace period, &cTNT &eand &aCreepers &eare &cdisabled"),
    COMMAND_GRACE_ALL_DISABLE("&3<player> &ehas &cdisabled &egrace period &cTNT &eand &aCreepers &eare &aenabled"),
    COMMAND_GRACE_DESCRIPTION("&eToggle grace status"),
    COMMAND_GRACE_NOTIFICATION("&eYou can &cnot &b<action> &eduring grace period!"),

    /*
     * Show Messages
     */
    COMMAND_SHOW_INVITATION("invitation is required"),
    COMMAND_SHOW_UNINVITED("no invitation is needed"),
    COMMAND_SHOW_NOHOME("n/a"),
    COMMAND_SHOW_BONUS(" (bonus: "),
    COMMAND_SHOW_PENALTY(" (penalty: "),
    COMMAND_SHOW_COMMANDDESCRIPTION("&eShow faction information"),
    COMMAND_SHOW_DEATHS_TIL_RAIDABLE("DTR: <value>"),
    COMMAND_SHOW_EXEMPT("This faction is exempt and cannot be seen."),

    /*
     * ShowClaims Messages
     */
    COMMAND_SHOWCLAIMS_HEADER("&6____________.[ &2<faction>'s claims &6].____________"),
    COMMAND_SHOWCLAIMS_FORMAT("&8[<world>]:"),
    COMMAND_SHOWCLAIMS_CHUNKSFORMAT("&8(&b{x}&8,&b{z}&8)"),
    COMMAND_SHOWCLAIMS_DESCRIPTION("&eshow your factions claims!"),

    /*
     * ShowInvite Messages
     */
    COMMAND_SHOWINVITES_PENDING("Players with pending invites: "),
    COMMAND_SHOWINVITES_CLICKTOREVOKE("Click to revoke invite for <player>"),
    COMMAND_SHOWINVITES_DESCRIPTION("&eShow pending faction invites"),

    /*
     * Status Messages
     */
    COMMAND_STATUS_FORMAT("%1$s Power: %2$s Last Seen: %3$s"),
    COMMAND_STATUS_ONLINE("Online"),
    COMMAND_STATUS_AGOSUFFIX(" ago."),
    COMMAND_STATUS_DESCRIPTION("&eShow the status of a player"),

    /*
     * STRIKE MESSAGES
     */
    COMMAND_STRIKES_SELF_GIVE("&8(&6Factions&8) &eYou have added a &bstrike to &b<faction>"),
    COMMAND_STRIKES_ALL_GIVE("&b<faction> &ehas received a strike! Reason : &b<reason>"),
    COMMAND_STRIKES_NONE("&8(&6Factions&8) &b<faction> &ehas no strikes"),
    COMMAND_STRIKES_TARGET_INVALID("&8(&6Factions&8) &eThe faction &b<faction> &eis invalid."),
    COMMAND_STRIKES_DESCRIPTION("&eSet strikes on factions to warn them"),
    COMMAND_STRIKES_GIVE_DESCRIPTION("&eGive a faction a strike"),
    COMMAND_STRIKES_INFO_DESCRIPTION("&eGet a faction's strikes"),

    /*
     * Stealth Messages
     */
    COMMAND_STEALTH_DESCRIPTION("&eEnable and Disable Stealth Mode"),
    COMMAND_STEALTH_ENABLE("&cYou will no longer disable nearby players in faction fly."),
    COMMAND_STEALTH_DISABLE("&cYou will now disable other nearby players in faction fly."),

    /*
     * Stuck Messages
     */
    COMMAND_STUCK_TIMEFORMAT("m 'minutes', s 'seconds.'"),
    COMMAND_STUCK_CANCELLED("&eTeleport &bcancelled &ebecause you were damaged"),
    COMMAND_STUCK_OUTSIDE("&eTeleport &bcancelled &ebecause you left &b<radius> &eblock radius"),
    COMMAND_STUCK_EXISTS("&eYou are already teleporting, you must wait &b<time>"),
    COMMAND_STUCK_START("&eTeleport will commence in &b<time>&e. Don't take or deal damage. "),
    COMMAND_STUCK_TELEPORT("&eTeleported safely to &b<x>&e, &b<y>&e, &b<z>&e."),
    COMMAND_STUCK_DESCRIPTION("&eSafely teleports you out of enemy faction"),

    /*
     * See Chunk Messages
     */
    COMMAND_SEECHUNK_DESCRIPTION("&eSee chunk outlines"),
    COMMAND_SEECHUNK_ENABLED("&eChunk outlines are now &aenabled&e!"),
    COMMAND_SEECHUNK_DISABLED("&eChunk outlines are now &cdisabled&e!"),

    /*
     * Credit Messages
     */
    COMMAND_CREDITS_TARGET_INVALID("&eThe faction &b<faction> &eis invalid."),
    COMMAND_CREDITS_GIVE_SUCCESS("&eYou have given &b<point> &epoints to &b<faction>."),
    COMMAND_CREDITS_TAKE("COMMAND.CREDITS.TAKE.SUCCESS", "&eYou have taken &b<point> &epoints from &b<faction>."),
    COMMAND_CREDITS_CLEAR("&eYou have cleared &b<faction> &epoints!"),
    COMMAND_CREDITS_CURRENT("&eYour faction has &b<point> &epoints"),
    COMMAND_CREDITS_TARGET("&b<faction> &efaction has &b<point> &epoints"),
    COMMAND_CREDITS_DESCRIPTION("&eCommand to see the amount of points you have"),
    COMMAND_CREDITS_GIVE_DESCRIPTION("&eGives points to a factions"),
    COMMAND_CREDITS_TAKE_DESCRIPTION("&eTakes a factions points from their balance"),
    COMMAND_CREDITS_BALANCE_DESCRIPTION("&eView a factions points balance"),

    /*
     * Shop Messages
     */
    COMMAND_SHOP_DESCRIPTION("&eOpens up the faction point shop"),
    COMMAND_SHOP_PURCHASE("&eFaction points spent. Reward commands submitted."),
    COMMAND_SHOP_NOTENOUGH("&cYou do not have enough points"),
    COMMAND_SHOP_UNAVAILABLE("&cThis offer is unavailable. No points were spent."),
    COMMAND_SHOP_REVIEW("&cReward delivery could not be confirmed. Contact staff before buying again."),
    COMMAND_SHOP_VAULT_NOTENOUGH("&cYou do not have enough money"),

    /*
     * Tag Messages
     */
    COMMAND_TAG_TAKEN("&eThat tag is already taken"),
    COMMAND_TAG_FACTION("&3<player> &echanged your faction tag to &b<tag>"),
    COMMAND_TAG_CHANGED("&eThe faction &b<faction> &echanged their name to &b<tag>."),
    COMMAND_TAG_DESCRIPTION("&eChange the faction tag"),

    /*
     * Tittle Messages
     */
    COMMAND_TITLE_CHANGED("&3<player> &echanged a title: &3<victim>"),
    COMMAND_TITLE_DESCRIPTION("&eSet or remove a players title"),

    /*
     * Rules Messages
     */
    COMMAND_RULES_DESCRIPTION("&eSet/Remove/Add rules!"),
    COMMAND_RULES_ADD_INVALIDARGS("&ePlease include a rule!"),
    COMMAND_RULES_SET_INVALIDARGS("&ePlease include a line number & rule!"),
    COMMAND_RULES_REMOVE_INVALIDARGS("&ePlease include a line number!"),
    COMMAND_RULES_ADD_SUCCESS("&eRule added successfully!"),
    COMMAND_RULES_REMOVE_SUCCESS("&eRule removed successfully!"),
    COMMAND_RULES_CLEAR_SUCCESS("&eRule cleared successfully!"),

    /*
     * Leave Messages
     */
    LEAVE_PASSADMIN("&eYou must give the admin role to someone else first."),
    LEAVE_NEGATIVEPOWER("&eYou cannot leave until your power is positive."),
    LEAVE_LEFT("&3<player> &eleft faction &b<faction>"),
    LEAVE_DESCRIPTION("&eLeave your faction"),

    /*
     * Generic Messages
     */
    GENERIC_INVALIDCOMMAND("&eIncorrect Usage : &b<command>"),
    GENERIC_YOU("you"),
    GENERIC_YOURFACTION("your faction"),
    GENERIC_NOPERMISSION("&cYou do not have permission \"%1$s\" required to %2$s."),
    GENERTIC_ACTION_NOPERMISSION("&cYou do not have permission to use <action>"),
    GENERIC_FPERM_NOPERMISSION("&cThe faction leader does not allow you to <action>."),
    GENERIC_DOTHAT("do that"),  //Ugh nuke this from high orbit
    GENERIC_NOPLAYERMATCH("&eNo player match found for \"<player>\"."),
    GENERIC_NOPLAYERFOUND("&eNo player \"<player>\" could not be found."),
    GENERIC_ARGS_TOOFEW("&6_____________.[ &2Incorrect Usage &6]._____________"),
    GENERIC_ARGS_TOOMANY("&eThis sub command &b<value> &ecouldn't be found.\n&eUse &b/f &eto see all commands."),
    GENERIC_DEFAULTDESCRIPTION("Default faction description :("),
    GENERIC_OWNERS("Owner(s): <owners>"),
    GENERIC_PUBLICLAND("Public faction land."),
    GENERIC_FACTIONLESS("factionless"),
    GENERIC_SERVERADMIN("A server admin"),
    GENERIC_FPERM_OWNER_NOPERMISSION("&eThis land is ownerclaimed, you need to be an owner to <action> it."),
    GENERIC_INFINITY("∞"),
    GENERIC_PLAYERONLY("This command can only be used by ingame players."),
    GENERIC_ASKYOURLEADER(" Ask your leader to:"),
    GENERIC_YOUSHOULD("You should:"),
    GENERIC_YOUMAYWANT("You may want to: <usage>"),
    GENERIC_FACTIONTAG_TOOSHORT("The faction tag can't be shorter than %1$s chars."),
    GENERIC_FACTIONTAG_TOOLONG("The faction tag can't be longer than %1$s chars."),
    GENERIC_FACTIONTAG_ALPHANUMERIC("Faction tag must be alphanumeric. \"%1$s\" is not allowed."),
    GENERIC_PLACEHOLDER("<This is a placeholder for a message you should not see>"),
    GENERIC_NOTENOUGHMONEY("&cYou do not have enough money!"),
    GENERIC_MONEYTAKE("&b<amount> &ehas been taken from your account."),
    GENERIC_NOFACTION_FOUND("&cCould not find a faction with that name!"),
    GENERIC_YOUMUSTBE("&eYour must be at least &b<role> &eto do this!"),
    GENERIC_MEMBERONLY("&eYou must be in a &bfaction &eto do this!"),
    GENERIC_COMMANDDISABLED("This command is currently disabled!"),

    /*
     * ASCII compass (for chat map)
     */
    COMPASS_SHORT_NORTH("N"),
    COMPASS_SHORT_EAST("E"),
    COMPASS_SHORT_SOUTH("S"),
    COMPASS_SHORT_WEST("W"),

    /*
     * Economy stuff
     */
    ECON_OFF("no <value>"),
    ECON_FORMAT("###,###.###"),

    /**
     * Relations Messages
     */
    RELATION_MEMBER_SINGULAR("member"),
    RELATION_ALLY_SINGULAR("ally"),
    RELATION_TRUCE_SINGULAR("truce"),
    RELATION_NEUTRAL_SINGULAR("neutral"),
    RELATION_ENEMY_SINGULAR("enemy"),

    /*
     * Region Messages
     */
    REGION_SAFEZONE("safezone"),
    REGION_PEACEFUL("peaceful territory"),

    /*
     * Player Warning Messages
     */
    PLAYER_CANTHURT("&eYou may not harm other players in &b<faction>"),
    PLAYER_SAFEAUTO("&eThis land is now a &6safezone&e."),
    PLAYER_WARAUTO("&eThis land is now a &cwarzone&e."),
    PLAYER_USE_WILDERNESS("&eYou can &cnot &euse &b<material> &ein the &awilderness&e."),
    PLAYER_USE_SAFEZONE("&eYou can &cnot &euse &b<material> &ein a &6safezone&e."),
    PLAYER_USE_WARZONE("&eYou can &cnot &euse &b<material> &ein a &cwarzone&e."),
    PLAYER_USE_TERRITORY("&eYou can &cnot &b<action> &ein the territory of &b<faction>."),
    PLAYER_COMMAND_WARZONE("&eYou can &cnot &euse the command &b<command> &ein &cwarzone."),
    PLAYER_COMMAND_NEUTRAL("&eYou can &cnot &euse the command &b<command> &ein &fneutral &eterritory."),
    PLAYER_COMMAND_ENEMY("&eYou can &cnot &euse the command &b<command> &ein &cenemy &eterritory."),
    PLAYER_COMMAND_PERMANENT(
            "&eYou can &cnot &euse the command &b<command> &ebecause you are in a &bpermanent &efaction."
    ),
    PLAYER_COMMAND_ALLY("&eYou can &cnot use the command &b<command> &ein &dally &eterritory."),
    PLAYER_COMMAND_WILDERNESS("&eYou can &cnot &euse the command &b<command> &ein the &awilderness."),

    PLAYER_PVP_LOGIN("&eYou can &cnot &ehurt other players for &b<time> &eseconds after logging in."),
    PLAYER_PVP_REQUIREFACTION("&eYou can &cnot &ehurt other players until you join a faction."),
    PLAYER_PVP_FACTIONLESS("&eYou can &cnot &ehurt players who are not currently in a faction."),
    PLAYER_PVP_NEUTRAL("&eYou can &cnot &ehurt neutral factions. Declare them as an enemy."),
    PLAYER_PVP_CANTHURT("&eYou can &cnot &ehurt &3<player>."),

    PLAYER_PVP_NEUTRALFAIL(
            "&eYou can &cnot &ehurt &3<player> &ein their own territory unless you declare them as an enemy."
    ),
    PLAYER_PVP_TRIED("&3<player> &etried to hurt you."),

    /*
     * Notifications
     */
    FACTION_LEAVE("faction-leave", "&eLeaving &b<old>&e, &eEntering &3<new>"),
    FACTION_LOGIN("faction-login", "&3<player> &elogged in. <balance>"),
    FACTION_LOGOUT("faction-logout", "&3<player> &elogged out.. <balance>"),

    /*
     * Region Names
     */
    WILDERNESS("wilderness", "&2Wilderness"),
    WILDERNESS_DESCRIPTION("wilderness-description", ""),
    WARZONE("warzone", "&4Warzone"),
    WARZONE_DESCRIPTION("warzone-description", "Not the safest place to be."),
    SAFEZONE("safezone", "&6Safezone"),
    SAFEZONE_DESCRIPTION("safezone-description", "Free from pvp and monsters."),
    NOFACTION_PREFIX("nofactions-prefix", "&6[&a-&6]&r"),

    /*
     * Raidable Messages
     */
    RAIDABLE_TRUE("true"),
    RAIDABLE_FALSE("false"),

    /*
     * Warmups
     */
    WARMUPS_NOTIFY_FLIGHT("&eFlight will enable in &b<delay> &eseconds."),
    WARMUPS_NOTIFY_TELEPORT("&eYou will teleport to &b<action> &ein &b<delay> &eseconds."),
    WARMUPS_ALREADY("&eYou are already warming up."),
    WARMUPS_CANCELLED("&eYou have cancelled your warmup."),

    /*
     * SOTW MESSAGES
     */
    COMMAND_SOTW_SELF_ENABLE("&eYou have &aenabled &bSOTW"),
    COMMAND_SOTW_SELF_DISABLE("&eYou have &cdisabled &bSOTW"),
    COMMAND_SOTW_ALL_ENABLE("&3<player> &ehas &aenabled &bSOTW"),
    COMMAND_SOTW_ALL_DISABLE("&3<player> &ehas &cdisabled &bSOTW"),
    COMMAND_SOTW_DESCRIPTION("&eDisable Flying, Spawner Placement"),

    /*
     * DRAIN MESSAGES
     */
    COMMAND_DRAIN_DESCRIPTION("&eTake money from your faction members"),
    COMMAND_DRAIN_ALL_EMPTY("&eYour faction has no money to drain!"),
    COMMAND_DRAIN_ALL_MESSAGE("&eYou have drained &2$&a<amount> &efrom your faction members!"),
    COMMAND_DRAIN_PLAYERMISSING("&eThis player does not exist!"),
    COMMAND_DRAIN_CANNOTSELFDRAIN("&eYou can not self drain yourself!"),
    COMMAND_DRAIN_NOTINFACTION("&3<player> &eis not in your faction!"),
    COMMAND_DRAIN_PERMISSIONBYPASS("&eThis player has permission to bypass! Remove their perms from /f perm"),
    COMMAND_DRAIN_USE("&eYou have drained &2$&a<amount> &efrom &3<player>"),

    WILD_TELEPORT_DESCRIPTION("&eTeleport to a random location in the wilderness."),
    WILD_TELEPORT_TELEPORTED("&eYou have been teleported to a random location in the wilderness."),
    WILD_TELEPORT_FAILED("&eWe have attempted to find you a location of wilderness and had no luck!"),

    /*
     * REGION MESSAGES
     */
    REGION_SELECTION_CORNER("&eYou have selected pos &b<pos> <x> <z>"),
    REGION_WAND_GIVEN("&eA region wand was given to you!"),
    REGION_MISSING_SELECTION("&ePlease select a region by right clicking and left clicking 2 different corners!"),
    REGION_NOT_VALIDATED(
            "&cThe region selection does not fill the requirements needed! "
                    + "(Missing faction claim somewhere in between!)"
    ),
    REGION_SELECTION_SET("&eYou have set the region selection!"),
    REGION_WAND_DESCRIPTION("&aSelect 2 vectors to create a region with the region wand"),
    REGION_WAND_GIVE_DESCRIPTION("&aGive yourself/someone the region selection wand"),
    REGION_WAND_CLAIM_DESCRIPTION("&aForcefully have a region be claimed by a given faction");



    public static SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT.toString());

    private final String path;
    private String def;

    /**
     * Lang enum constructor.
     *
     * @param path  The string path.
     * @param start The default string.
     */
    TL(String path, String start) {
        this.path = path;
        this.def = start;
    }

    /**
     * Lang enum constructor. Use this when your desired path simply exchanges '_' for '.'
     *
     * @param start The default string.
     */
    TL(String start) {
        this.path = this.name().replace('_', '.');
        this.def = start;
    }

    public String getPath() {
        return path;
    }

    public static void print(Level lvl, String message) {
        Bukkit.getLogger().log(lvl, "[Factions] " + message);
    }

    public static void print(Level lvl, String message, Throwable failure) {
        Bukkit.getLogger().log(lvl, "[Factions] " + message, failure);
    }

    public static void print(Level lvl, String message, Refactor... placeholders) {
        Bukkit.getLogger().log(lvl, "[Factions] " + MessageDispatcher.plain(message, placeholders));
    }

    @Override
    public String toString() {
        return MessageDispatcher.plain(getDefault());
    }

    public String toString(Refactor... placeholders) {
        return MessageDispatcher.plain(getDefault(), placeholders);
    }

    public void print(Refactor... placeholders) {
        print(Level.INFO, getDefault(), placeholders);
    }

    public void setDefault(String message) {
        this.def = message;
    }

    public String getDefault() {
        return this.def;
    }

    public void send(FPlayer fPlayer) {
        if (fPlayer == null) return;
        MessageDispatcher.send(fPlayer.getPlayer(), getDefault());
    }

    public void send(CommandSender sender) {

        MessageDispatcher.send(sender, getDefault());
    }

    public void send(FPlayer fPlayer, Refactor... placeholders) {
        if (fPlayer == null) return;
        MessageDispatcher.send(fPlayer.getPlayer(), getDefault(), placeholders);
    }

    public void send(CommandSender sender, Refactor... placeHolders) {

        MessageDispatcher.send(sender, getDefault(), placeHolders);
    }

    public void send(Faction faction) {
        for (FPlayer player : faction.getFPlayersWhereOnline(true)) {
            MessageDispatcher.send(player.getPlayer(), getDefault());
        }
    }

    public void send(Faction faction, Refactor... placeholders) {
        for (FPlayer player : faction.getFPlayersWhereOnline(true)) {
            MessageDispatcher.send(player.getPlayer(), getDefault(), placeholders);
        }
    }

    public static void broadcast(String message, Refactor... placeholders) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            MessageDispatcher.send(player, message, placeholders);
        }
    }

    public static void message(Faction faction, String message) {
        for (FPlayer player : faction.getFPlayersWhereOnline(true)) {
            MessageDispatcher.send(player.getPlayer(), message);
        }
    }

    public static void message(Faction faction, List<String> message, Refactor... placeholders) {
        for (FPlayer player : faction.getFPlayersWhereOnline(true)) {

            Player onlinePlayer = player.getPlayer();

            message.forEach(m -> MessageDispatcher.send(onlinePlayer, m, placeholders));
        }
    }

    public static void message(FPlayer fplayer, String message) {
        Player player = fplayer.getPlayer();
        MessageDispatcher.send(player, message);
    }

    public static void message(FPlayer sender, String message, Refactor... placeHolders) {
        Player player = sender.getPlayer();
        MessageDispatcher.send(player, message, placeHolders);
    }

    public static void message(FPlayer sender, List<String> message) {
        Player player = sender.getPlayer();
        message.forEach(m -> MessageDispatcher.send(player, m));
    }

    public static void message(FPlayer sender, List<String> message, Refactor... placeHolders) {
        Player player = sender.getPlayer();
        message.forEach(m -> MessageDispatcher.send(player, m, placeHolders));
    }

    public static void message(CommandSender sender, String message) {
        MessageDispatcher.send(sender, message);
    }

    public static void message(CommandSender sender, String message, Refactor... placeHolders) {
        MessageDispatcher.send(sender, message, placeHolders);
    }

    public static void message(CommandSender sender, List<String> message) {
        message.forEach(m -> {

            MessageDispatcher.send(sender, m);
        });
    }

    public static void message(CommandSender sender, List<String> message, Refactor... placeHolders) {
        message.forEach(m -> {

            MessageDispatcher.send(sender, m, placeHolders);
        });    }
}
