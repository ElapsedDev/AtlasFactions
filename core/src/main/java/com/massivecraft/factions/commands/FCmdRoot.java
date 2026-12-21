package com.massivecraft.factions.commands;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CoordinationSettings;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.admin.*;
import com.massivecraft.factions.commands.alts.CmdAlts;
import com.massivecraft.factions.commands.bank.CmdBank;
import com.massivecraft.factions.commands.chat.*;
import com.massivecraft.factions.commands.claim.*;
import com.massivecraft.factions.commands.defaults.*;
import com.massivecraft.factions.commands.exp.CmdExp;
import com.massivecraft.factions.commands.homes.CmdAHome;
import com.massivecraft.factions.commands.homes.CmdHome;
import com.massivecraft.factions.commands.homes.CmdHomeSet;
import com.massivecraft.factions.commands.media.CmdPaypalSee;
import com.massivecraft.factions.commands.media.CmdPaypalSet;
import com.massivecraft.factions.commands.misc.*;
import com.massivecraft.factions.commands.points.CmdPoints;
import com.massivecraft.factions.commands.power.*;
import com.massivecraft.factions.commands.raidclaim.CmdRaidClaim;
import com.massivecraft.factions.commands.relations.CmdRelationAlly;
import com.massivecraft.factions.commands.relations.CmdRelationEnemy;
import com.massivecraft.factions.commands.relations.CmdRelationNeutral;
import com.massivecraft.factions.commands.relations.CmdRelationTruce;
import com.massivecraft.factions.commands.roles.*;
import com.massivecraft.factions.commands.roster.*;
import com.massivecraft.factions.commands.settings.*;
import com.massivecraft.factions.commands.shields.CmdLockShield;
import com.massivecraft.factions.commands.shields.CmdResetShield;
import com.massivecraft.factions.commands.shields.CmdShield;
import com.massivecraft.factions.commands.strikes.CmdStrikes;
import com.massivecraft.factions.commands.tnt.CmdTnt;
import com.massivecraft.factions.commands.wand.CmdWand;
import com.massivecraft.factions.commands.warps.CmdDelFWarp;
import com.massivecraft.factions.commands.warps.CmdFWarp;
import com.massivecraft.factions.commands.warps.CmdSetFWarp;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryHook;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.logging.Level;

public class FCmdRoot extends FCommand implements CommandExecutor {

    public final CmdDuties cmdTasks = new CmdDuties(false);
    public final CmdDuties cmdAttendance = new CmdDuties(true);

    public final CmdRecruitment cmdProfile = new CmdRecruitment(Permission.PROFILE, TL.COMMAND_PROFILE_DESCRIPTION, "profile");
    public final CmdRecruitment cmdLff = new CmdRecruitment(Permission.LFF, TL.COMMAND_LFF_DESCRIPTION, "lff");
    public final CmdRecruitment cmdRecruit = new CmdRecruitment(Permission.RECRUIT, TL.COMMAND_RECRUIT_DESCRIPTION, "recruit");
    public final CmdRecruitment cmdApply = new CmdRecruitment(Permission.APPLY, TL.COMMAND_APPLY_DESCRIPTION, "apply");
    public final CmdRecruitment cmdApplications = new CmdRecruitment(Permission.APPLICATIONS, TL.COMMAND_APPLICATIONS_DESCRIPTION, "applications");
    public final CmdRecruitment cmdRecruitAdmin = new CmdRecruitment(Permission.RECRUIT_ADMIN, TL.COMMAND_RECRUIT_ADMIN_DESCRIPTION, "recruitadmin");
    public final CmdDashboard cmdRaids = new CmdDashboard(Permission.RAIDS, MenuType.RAID_REPORTS,
            TL.COMMAND_RAIDS_DESCRIPTION, "raids");
    public final CmdDashboard cmdMenu = new CmdDashboard(Permission.MENU, MenuType.DASHBOARD,
            TL.COMMAND_MENU_DESCRIPTION, "menu");
    public final CmdDashboard cmdActivity = new CmdDashboard(Permission.ACTIVITY, MenuType.ACTIVITY,
            TL.COMMAND_ACTIVITY_DESCRIPTION, "activity", "playtime");
    public final CmdDashboard cmdContributions = new CmdDashboard(Permission.CONTRIBUTIONS, MenuType.CONTRIBUTIONS,
            TL.COMMAND_CONTRIBUTIONS_DESCRIPTION, "contributions");
    public final CmdDashboard cmdLevels = new CmdDashboard(Permission.LEVELS, MenuType.LEVELS,
            TL.COMMAND_LEVELS_DESCRIPTION, "levels", "level");
    public final CmdDashboard cmdAchievements = new CmdDashboard(Permission.ACHIEVEMENTS, MenuType.ACHIEVEMENTS,
            TL.COMMAND_ACHIEVEMENTS_DESCRIPTION, "achievements", "achievement");
    public final CmdDashboard cmdPerks = new CmdDashboard(Permission.PERKS, MenuType.PERKS,
            TL.COMMAND_PERKS_DESCRIPTION, "perks", "perk");
    public final CmdDashboard cmdQuests = new CmdDashboard(Permission.QUESTS, MenuType.QUESTS,
            TL.COMMAND_QUESTS_DESCRIPTION, "quests", "quest");
    public final CmdDashboard cmdCheck = new CmdDashboard(Permission.CHECK, MenuType.CHECK,
            TL.COMMAND_CHECK_DESCRIPTION, "check");
    public final CmdConfirmCheck cmdCheckWalls = new CmdConfirmCheck(CheckType.WALLS, Permission.CHECK_WALLS);
    public final CmdConfirmCheck cmdCheckBuffers = new CmdConfirmCheck(CheckType.BUFFERS, Permission.CHECK_BUFFERS);
    public final CmdDashboard cmdChecks = new CmdDashboard(Permission.CHECKS, MenuType.CHECK_HISTORY,
            TL.COMMAND_CHECKS_DESCRIPTION, "checks");
    public final CmdDashboard cmdChecksTop = new CmdDashboard(Permission.CHECKS_TOP, MenuType.CHECK_RANKINGS,
            TL.COMMAND_CHECKS_TOP_DESCRIPTION, "top");
    public final CmdCoordination cmdAlert = new CmdCoordination(Permission.ALERT,
            TL.COMMAND_ALERT_DESCRIPTION, "alert");
    public final CmdCoordination cmdPanic = new CmdCoordination(Permission.PANIC,
            TL.COMMAND_PANIC_DESCRIPTION, "panic");
    public final CmdDashboard cmdAlerts = new CmdDashboard(Permission.ALERTS, MenuType.ALERTS,
            TL.COMMAND_ALERTS_DESCRIPTION, "alerts");
    public final CmdDashboard cmdAlertsSettings = new CmdDashboard(Permission.ALERTS_SETTINGS, MenuType.ALERT_SETTINGS,
            TL.COMMAND_ALERTS_SETTINGS_DESCRIPTION, "settings");
    public final CmdCoordination cmdRally = new CmdCoordination(Permission.RALLY,
            TL.COMMAND_RALLY_DESCRIPTION, "rally");
    public final CmdCoordination cmdRallySet = new CmdCoordination(Permission.RALLY_SET,
            TL.COMMAND_RALLY_SET_DESCRIPTION, "set");
    public final CmdCoordination cmdRallyClear = new CmdCoordination(Permission.RALLY_CLEAR,
            TL.COMMAND_RALLY_CLEAR_DESCRIPTION, "clear");
    public final CmdCoordination cmdPing = new CmdCoordination(Permission.PING,
            TL.COMMAND_PING_DESCRIPTION, "ping");
    public final CmdDashboard cmdDefense = new CmdDashboard(Permission.DEFENSE, MenuType.DEFENSE,
            TL.COMMAND_DEFENSE_DESCRIPTION, "defense");

    public CmdWild cmdWild = new CmdWild();
    public CmdShield cmdShield = new CmdShield();
    public CmdSotw cmdSotw = new CmdSotw();
    public CmdSpawner cmdSpawner = new CmdSpawner();
    public CmdDrain cmdDrain = new CmdDrain();
    public CmdAdmin cmdAdmin = new CmdAdmin();
    public CmdAutoClaim cmdAutoClaim = new CmdAutoClaim();
    public CmdBypass cmdBypass = new CmdBypass();
    public CmdChat cmdChat = new CmdChat();
    public CmdChatSpy cmdChatSpy = new CmdChatSpy();
    public CmdClaim cmdClaim = new CmdClaim();
    public CmdConfig cmdConfig = new CmdConfig();
    public CmdCreate cmdCreate = new CmdCreate();
    public CmdDeinvite cmdDeinvite = new CmdDeinvite();
    public CmdDescription cmdDescription = new CmdDescription();
    public CmdDisband cmdDisband = new CmdDisband();
    public CmdFocus cmdFocus = new CmdFocus();
    public CmdHelp cmdHelp = new CmdHelp();
    public CmdHealth cmdHealth = new CmdHealth();
    public CmdHome cmdHome = new CmdHome();
    public CmdInvite cmdInvite = new CmdInvite();
    public CmdJoin cmdJoin = new CmdJoin();
    public CmdKick cmdKick = new CmdKick();
    public CmdLeave cmdLeave = new CmdLeave();
    public CmdList cmdList = new CmdList();
    public CmdLock cmdLock = new CmdLock();
    public CmdMap cmdMap = new CmdMap();
    public CmdMod cmdMod = new CmdMod();
    public CmdOpen cmdOpen = new CmdOpen();
    public CmdOwner cmdOwner = new CmdOwner();
    public CmdOwnerList cmdOwnerList = new CmdOwnerList();
    public CmdPermanent cmdPermanent = new CmdPermanent();
    public CmdPermanentPower cmdPermanentPower = new CmdPermanentPower();
    public CmdPowerBoost cmdPowerBoost = new CmdPowerBoost();
    public CmdPower cmdPower = new CmdPower();
    public CmdRelationAlly cmdRelationAlly = new CmdRelationAlly();
    public CmdRelationEnemy cmdRelationEnemy = new CmdRelationEnemy();
    public CmdRelationNeutral cmdRelationNeutral = new CmdRelationNeutral();
    public CmdRelationTruce cmdRelationTruce = new CmdRelationTruce();
    public CmdReload cmdReload = new CmdReload();
    public CmdSafeunclaimall cmdSafeunclaimall = new CmdSafeunclaimall();
    public CmdSaveAll cmdSaveAll = new CmdSaveAll();
    public CmdHomeSet cmdSethome = new CmdHomeSet();
    public CmdShow cmdShow = new CmdShow();
    public CmdStatus cmdStatus = new CmdStatus();
    public CmdStealth cmdStealth = new CmdStealth();
    public CmdStuck cmdStuck = new CmdStuck();
    public CmdTag cmdTag = new CmdTag();
    public CmdTitle cmdTitle = new CmdTitle();
    public CmdToggleAllianceChat cmdToggleAllianceChat = new CmdToggleAllianceChat();
    public CmdUnclaim cmdUnclaim = new CmdUnclaim();
    public CmdUnclaimall cmdUnclaimall = new CmdUnclaimall();
    public CmdVersion cmdVersion = new CmdVersion();
    public CmdWarunclaimall cmdWarunclaimall = new CmdWarunclaimall();
    public CmdShowInvites cmdShowInvites = new CmdShowInvites();
    public CmdAnnounce cmdAnnounce = new CmdAnnounce();

    public CmdSeeChunk cmdSeeChunk = new CmdSeeChunk();
    public CmdFWarp cmdFWarp = new CmdFWarp();
    public CmdSetFWarp cmdSetFWarp = new CmdSetFWarp();
    public CmdDelFWarp cmdDelFWarp = new CmdDelFWarp();
    public CmdModifyPower cmdModifyPower = new CmdModifyPower();
    public CmdLogins cmdLogins = new CmdLogins();
    public CmdClaimLine cmdClaimLine = new CmdClaimLine();
    public CmdAHome cmdAHome = new CmdAHome();
    public CmdPerm cmdPerm = new CmdPerm();
    public CmdPromote cmdPromote = new CmdPromote();
    public CmdDemote cmdDemote = new CmdDemote();
    public CmdSetDefaultRole cmdSetDefaultRole = new CmdSetDefaultRole();
    public CmdMapHeight cmdMapHeight = new CmdMapHeight();
    public CmdClaimAt cmdClaimAt = new CmdClaimAt();
    public CmdBan cmdban = new CmdBan();
    public CmdUnban cmdUnban = new CmdUnban();
    public CmdBanlist cmdbanlist = new CmdBanlist();
    public CmdRules cmdRules = new CmdRules();
    public CmdNear cmdNear = new CmdNear();
    public CmdUpgrades cmdUpgrades = new CmdUpgrades();
    public CmdVault cmdVault = new CmdVault();
    public CmdFly cmdFly = new CmdFly();
    public CmdColeader cmdColeader = new CmdColeader();
    public CmdInspect cmdInspect = new CmdInspect();
    public CmdAlts cmdAlts = new CmdAlts();
    public CmdCoords cmdCoords = new CmdCoords();
    public CmdShowClaims cmdShowClaims = new CmdShowClaims();
    public CmdLowPower cmdLowPower = new CmdLowPower();
    public CmdChest cmdChest = new CmdChest();
    public CmdParticle cmdParticle = new CmdParticle();
    public CmdGrace cmdGrace = new CmdGrace();
    public CmdStrikes cmdStrikes = new CmdStrikes();
    public CmdLockSpawners cmdLockSpawners = new CmdLockSpawners();
    public CmdReserve cmdReserve = new CmdReserve();
    public CmdShop cmdShop = new CmdShop();
    public CmdPoints cmdPoints = new CmdPoints();
    public CmdLogs cmdLogs = new CmdLogs();
    public CmdRoster cmdRoster = new CmdRoster();
    public CmdSettings cmdSettings = new CmdSettings();
    public CmdRaid cmdRaid = new CmdRaid();
    public CmdInventorySee cmdInventorySee = new CmdInventorySee();
    public CmdMission cmdMission = new CmdMission();

    public CmdFtop cmdFtop = new CmdFtop();
    public CmdPTop cmdPTop = new CmdPTop();

    public CmdTerritoryTitles cmdTerritoryTitles = new CmdTerritoryTitles();
    public CmdBaseRegion cmdBaseRegion = new CmdBaseRegion();
    public CmdRaidControl cmdRaidControl = new CmdRaidControl();
    public CmdRaidInfo cmdRaidInfo = new CmdRaidInfo();
    public CmdCorner cmdCorner = new CmdCorner();
    public CmdLockShield cmdLockShield = new CmdLockShield();
    public CmdResetShield cmdResetShield = new CmdResetShield();
    public CmdRaidClaim cmdRaidClaim = new CmdRaidClaim();
    public CmdWand cmdWand = new CmdWand();

    /*
     * Chat Commands
     */
    public CmdChatIgnore cmdChatIgnore = new CmdChatIgnore();
    public CmdChatUnignore cmdChatUnignore = new CmdChatUnignore();

    /*
     * Media Commands
     */
    public CmdPaypalSet cmdPaypalSet = new CmdPaypalSet();
    public CmdPaypalSee cmdPaypalSee = new CmdPaypalSee();

    /*
     * Vault Commands
     */
    public CmdBank cmdBank = new CmdBank();
    public CmdExp cmdExp = new CmdExp();
    public CmdTnt cmdTnt = new CmdTnt();

    public void updateCoordinationRoles(CoordinationSettings settings) {
        for (FCommand command : Arrays.asList(cmdAlert, cmdPanic, cmdAlerts, cmdAlertsSettings, cmdRally,
                cmdRallySet, cmdRallyClear, cmdPing, cmdDefense)) {
            CoordinationSettings.Rule rule = settings.getRules().get(command.requirements.permission);
            if (rule != null) command.requirements.role = rule.getRole();
        }
    }

    public FCmdRoot() {
        super();

        addAlias(Conf.baseCommandAliases);

        this.setHelpShort("The faction base command");

        this.helpLong.add(FactionsPlugin.getInstance().getTextUtil().parseTags("<i>This command contains all faction stuff."));

        AtlasConfig config = AtlasConfig.getInstance();
        addSubCommand(cmdWild, () -> config.getFaction().isWildCommand());
        addSubCommand(cmdWand, () -> config.getFaction().isWandCommand());
        addSubCommand(cmdCorner, () -> config.getFaction().isCornersCommand());
        addSubCommand(cmdRaidInfo, () -> config.getRaid().isEnabled());
        addSubCommand(cmdRaidControl, () -> config.getRaid().isEnabled());
        addSubCommand(cmdBaseRegion, () -> config.getFaction().isBaseRegionCommand());
        this.addSubCommand(this.cmdTerritoryTitles);
        this.addSubCommand(this.cmdChatUnignore);
        this.addSubCommand(this.cmdChatIgnore);
        addSubCommand(cmdFtop, () -> config.getFactionTop().isEnabled());
        addSubCommand(cmdPTop, () -> config.getFactionTop().isEnabled());
        addSubCommand(cmdMission, () -> config.getFaction().isMissionsCommand());
        this.addSubCommand(new CmdApi());
        addSubCommand(cmdTasks, () -> config.getDuties().isEnabled());
        addSubCommand(cmdAttendance, () -> config.getDuties().reportsEnabled());
        addSubCommand(cmdProfile, () -> config.getRecruitment().playersEnabled());
        addSubCommand(cmdLff, () -> config.getRecruitment().playersEnabled());
        addSubCommand(cmdRecruit, () -> config.getRecruitment().factionsEnabled());
        addSubCommand(cmdApply, () -> config.getRecruitment().applicationsEnabled());
        addSubCommand(cmdApplications, () -> config.getRecruitment().applicationsEnabled());
        addSubCommand(cmdRecruitAdmin, () -> config.getRecruitment().isEnabled());
        this.addSubCommand(new CmdLink());
        this.addSubCommand(this.cmdMenu);
        this.addSubCommand(this.cmdActivity);
        this.addSubCommand(this.cmdContributions);
        this.addSubCommand(this.cmdLevels);
        this.addSubCommand(this.cmdQuests);
        this.addSubCommand(this.cmdAchievements);
        this.addSubCommand(this.cmdPerks);
        addSubCommand(cmdRaids, () -> config.getRaid().isReportsEnabled());
        cmdCheck.addSubCommand(cmdCheckWalls);
        cmdCheck.addSubCommand(cmdCheckBuffers);
        cmdChecks.addSubCommand(cmdChecksTop);
        this.addSubCommand(cmdCheck);
        this.addSubCommand(cmdChecks);
        updateCoordinationRoles(AtlasConfig.getInstance().getCoordination());
        cmdAlerts.addSubCommand(cmdAlertsSettings);
        cmdRally.addSubCommand(cmdRallySet);
        cmdRally.addSubCommand(cmdRallyClear);
        this.addSubCommand(cmdAlert);
        this.addSubCommand(cmdAlerts);
        this.addSubCommand(cmdPanic);
        this.addSubCommand(cmdRally);
        this.addSubCommand(cmdPing);
        this.addSubCommand(cmdDefense);
        addSubCommand(cmdInventorySee, () -> config.getFaction().isInventorySeeCommand());
        this.addSubCommand(this.cmdSettings);
        this.addSubCommand(this.cmdLogs);
        addSubCommand(cmdShield, () -> config.getMenu().isShieldsEnabled());
        addSubCommand(cmdSpawner, () -> config.getFaction().isSpawnerMonitorCommand());
        this.addSubCommand(this.cmdSotw);
        this.addSubCommand(this.cmdDrain);
        this.addSubCommand(this.cmdAdmin);
        this.addSubCommand(this.cmdAutoClaim);
        this.addSubCommand(this.cmdBypass);
        this.addSubCommand(this.cmdChat);
        this.addSubCommand(this.cmdToggleAllianceChat);
        this.addSubCommand(this.cmdChatSpy);
        this.addSubCommand(this.cmdClaim);
        this.addSubCommand(this.cmdConfig);
        this.addSubCommand(this.cmdCreate);
        this.addSubCommand(this.cmdDeinvite);
        this.addSubCommand(this.cmdDescription);
        this.addSubCommand(this.cmdDisband);
        this.addSubCommand(this.cmdHelp);
        this.addSubCommand(this.cmdHealth);
        this.addSubCommand(this.cmdHome);
        this.addSubCommand(this.cmdInvite);
        this.addSubCommand(this.cmdJoin);
        this.addSubCommand(this.cmdKick);
        this.addSubCommand(this.cmdLeave);
        this.addSubCommand(this.cmdList);
        this.addSubCommand(this.cmdLock);
        this.addSubCommand(this.cmdMap);
        this.addSubCommand(this.cmdMod);
        this.addSubCommand(this.cmdOpen);
        this.addSubCommand(this.cmdOwner);
        this.addSubCommand(this.cmdOwnerList);
        this.addSubCommand(this.cmdPermanent);
        this.addSubCommand(this.cmdPermanentPower);
        this.addSubCommand(this.cmdPower);
        this.addSubCommand(this.cmdPowerBoost);
        this.addSubCommand(this.cmdRelationAlly);
        this.addSubCommand(this.cmdRelationEnemy);
        this.addSubCommand(this.cmdRelationNeutral);
        this.addSubCommand(this.cmdRelationTruce);
        this.addSubCommand(this.cmdReload);
        this.addSubCommand(this.cmdSafeunclaimall);
        this.addSubCommand(this.cmdSaveAll);
        this.addSubCommand(this.cmdSethome);
        this.addSubCommand(this.cmdShow);
        this.addSubCommand(this.cmdStatus);
        this.addSubCommand(this.cmdStealth);
        this.addSubCommand(this.cmdStuck);
        this.addSubCommand(this.cmdTag);
        this.addSubCommand(this.cmdTitle);
        this.addSubCommand(this.cmdUnclaim);
        this.addSubCommand(this.cmdUnclaimall);
        this.addSubCommand(this.cmdVersion);
        this.addSubCommand(this.cmdWarunclaimall);
        this.addSubCommand(this.cmdShowInvites);
        addSubCommand(cmdAnnounce, () -> config.getFaction().isAnnouncementsCommand());
        this.addSubCommand(this.cmdSeeChunk);
        this.addSubCommand(this.cmdFWarp);
        this.addSubCommand(this.cmdSetFWarp);
        this.addSubCommand(this.cmdDelFWarp);
        this.addSubCommand(this.cmdModifyPower);
        this.addSubCommand(this.cmdLogins);
        this.addSubCommand(this.cmdClaimLine);
        this.addSubCommand(this.cmdAHome);
        this.addSubCommand(this.cmdPerm);
        this.addSubCommand(this.cmdPromote);
        this.addSubCommand(this.cmdDemote);
        this.addSubCommand(this.cmdSetDefaultRole);
        this.addSubCommand(this.cmdMapHeight);
        this.addSubCommand(this.cmdClaimAt);
        this.addSubCommand(this.cmdban);
        this.addSubCommand(this.cmdUnban);
        this.addSubCommand(this.cmdbanlist);
        this.addSubCommand(this.cmdRules);
        this.addSubCommand(this.cmdNear);
        addSubCommand(cmdUpgrades, () -> config.getUpgrade().isEnabled());
        this.addSubCommand(this.cmdVault);
        this.addSubCommand(this.cmdColeader);
        this.addSubCommand(this.cmdCoords);
        this.addSubCommand(this.cmdShowClaims);
        addSubCommand(cmdLowPower, () -> config.getFaction().isLowPowerCommand());
        addSubCommand(cmdChest, () -> config.getFaction().isChestCommand());
        this.addSubCommand(this.cmdParticle);
        this.addSubCommand(this.cmdGrace);
        addSubCommand(cmdStrikes, () -> config.getFaction().isStrikesCommand());
        this.addSubCommand(this.cmdLockSpawners);
        addSubCommand(cmdLockShield, () -> config.getMenu().isShieldsEnabled());
        addSubCommand(cmdResetShield, () -> config.getMenu().isShieldsEnabled());

        addSubCommand(cmdReserve, () -> config.getFaction().isReserveCommand());
        this.addSubCommand(this.cmdPoints);
        this.addSubCommand(this.cmdShop);
        addSubCommand(cmdRaid, () -> config.getRaid().isEnabled());
        this.addSubCommand(this.cmdRaidClaim);
        this.addSubCommand(this.cmdBank);
        this.addSubCommand(this.cmdExp);
        addSubCommand(cmdTnt, () -> config.getFaction().isTntVaultCommand());
        this.addSubCommand(cmdAlts);

        if (AtlasConfig.getInstance().getFaction().isRosterCommand()) {
            addSubCommand(cmdRoster, () -> config.getFaction().isRosterCommand());
        }

        if (BlockHistoryHook.getStatus().isActive()) {
            TL.print(Level.INFO, "Found CoreProtect, enabling Inspect");
            this.addSubCommand(this.cmdInspect);
        }
        if (AtlasConfig.getInstance().getFaction().isFocusCommand()) {
            addSubCommand(this.cmdFocus);
        }

        if (AtlasConfig.getInstance().getFaction().isFlyCommand()) {
            this.addSubCommand(this.cmdFly);
        }

        if (AtlasConfig.getInstance().getFaction().isPaypalCommand()) {
            this.addSubCommand(this.cmdPaypalSet);
            this.addSubCommand(this.cmdPaypalSee);
        }
    }

    @Override
    public void perform(CommandContext context) {
        context.commandChain.add(this);
        this.cmdHelp.execute(context);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        this.execute(new CommandContext(sender, new ArrayList<>(Arrays.asList(args)), label));
        return true;
    }

    @Override
    public void addSubCommand(FCommand subCommand) {
        super.addSubCommand(subCommand);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.GENERIC_PLACEHOLDER;
    }

}
