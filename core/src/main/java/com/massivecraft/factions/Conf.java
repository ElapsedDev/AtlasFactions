package com.massivecraft.factions;

import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.cryptomorin.xseries.XMaterial;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.*;

public class Conf {

    private static final transient Conf i = new Conf();

    // Region Style
    public static List<String> baseCommandAliases = new ArrayList<>();
    public static boolean denyFlightIfInNoClaimingWorld = false;

    // Colors
    public static ChatColor colorMember = ChatColor.GREEN;
    public static ChatColor colorAlly = ChatColor.LIGHT_PURPLE;
    public static ChatColor colorTruce = ChatColor.AQUA;
    public static ChatColor colorNeutral = ChatColor.WHITE;
    public static ChatColor colorEnemy = ChatColor.RED;
    public static ChatColor colorPeaceful = ChatColor.GOLD;
    public static ChatColor colorWilderness = ChatColor.DARK_GREEN;
    public static ChatColor colorSafezone = ChatColor.GOLD;
    public static ChatColor colorWar = ChatColor.DARK_RED;

    // Power
    public static double powerPlayerMax = 100.0;
    public static double powerPlayerMin = -10.0;
    public static double powerPlayerStarting = 100.0;
    public static double powerPerMinute = 0.2; // Default health rate... it takes 5 min to heal one power
    public static double powerPerDeath = 5.0; // A death makes you lose 4 power
    public static boolean powerRegenOffline = false;  // does player power regenerate even while they're offline?
    public static double powerOfflineLossPerDay = 0.0;  // players will lose this much power per day offline
    public static double powerOfflineLossLimit = 0.0;  // players will no longer lose power from being offline once their power drops to this amount or less
    public static double powerFactionMax = 0.0;  // if greater than 0, the cap on how much power a faction can have (additional power from players beyond that will act as a "buffer" of sorts)
    public static String prefixLeader = "***";
    public static String prefixCoLeader = "**";
    public static String prefixMod = "*";
    public static String prefixRecruit = "-";
    public static String prefixNormal = "+";
    public static int factionTagLengthMin = 3;
    public static int factionTagLengthMax = 10;
    public static boolean factionTagForceUpperCase = false;
    public static boolean newFactionsDefaultOpen = false;

    // when faction membership hits this limit, players will no longer be able to join using /f join; default is 0, no limit
    public static int factionMemberLimit = 0;
    public static int factionAltMemberLimit = 0;

    // what faction ID to start new players in when they first join the server; default is 0, "no faction"
    public static String newPlayerStartingFactionID = "0";
    public static boolean showMapFactionKey = true;
    public static boolean showNeutralFactionsOnMap = true;
    public static boolean showEnemyFactionsOnMap = true;

    // Disallow joining/leaving/kicking while power is negative
    public static boolean canLeaveWithNegativePower = true;

    // Configuration for faction-only chat
    public static boolean factionOnlyChat = true;

    // Configuration on the Faction tag in chat messages.
    public static boolean chatTagEnabled = true;
    public static transient boolean chatTagHandledByAnotherPlugin = false;
    public static boolean chatTagRelationColored = true;
    public static String chatTagReplaceString = "[FACTION]";
    public static String chatTagReplaceTitleString = "[FACTION_TITLE]";
    public static String chatTagInsertAfterString = "";
    public static String chatTagInsertBeforeString = "";
    public static int chatTagInsertIndex = 0;
    public static boolean chatTagPadBefore = false;
    public static boolean chatTagPadAfter = true;
    public static String chatTagFormat = "%s" + ChatColor.WHITE;
    public static String factionChatFormat = ChatColor.GREEN + "FACTION: " + "%s:" + ChatColor.WHITE + " %s";
    public static String allianceChatFormat = ChatColor.LIGHT_PURPLE + "ALLY: " + "%s:" + ChatColor.WHITE + " %s";
    public static String truceChatFormat = ChatColor.AQUA + "TRUCE: " + "%s:" + ChatColor.WHITE + " %s";
    public static String modChatFormat = ChatColor.RED + "MOD: " + "%s:" + ChatColor.WHITE + " %s";
    public static int stealthFlyCheckRadius = 32;
    public static boolean noEnderpearlsInFly = false;
    public static boolean broadcastDescriptionChanges = false;
    public static boolean broadcastTagChanges = false;
    public static double saveToFileEveryXMinutes = 30.0;
    public static double autoLeaveAfterDaysOfInactivity = 10.0;
    public static double autoLeaveRoutineRunsEveryXMinutes = 5.0;
    public static int autoLeaveRoutineMaxMillisecondsPerTick = 5;  // 1 server tick is roughly 50ms, so default max 10% of a tick
    public static boolean autoLeaveDeleteFPlayerData = true; // Let them just remove player from Faction.
    public static boolean worldGuardChecking = false;
    public static boolean worldGuardBuildPriority = false;

    // server logging options
    public static boolean logFactionDisband = true;
    public static boolean logFactionJoin = true;
    public static boolean logFactionKick = true;
    public static boolean logFactionLeave = true;
    public static boolean logLandUnclaims = true;

    // prevent some potential exploits
    public static boolean handleExploitInteractionSpam = true;
    public static boolean handleExploitTNTWaterlog = false;
    public static boolean handleExploitLiquidFlow = false;
    public static boolean homesEnabled = true;
    public static boolean homesMustBeInClaimedTerritory = true;
    public static boolean homesTeleportToOnDeath = true;
    public static boolean homesRespawnFromNoPowerLossWorlds = true;
    public static boolean homesTeleportCommandEnabled = true;
    public static boolean homesTeleportCommandEssentialsIntegration = true;
    public static boolean homesTeleportCommandSmokeEffectEnabled = true;
    public static float homesTeleportCommandSmokeEffectThickness = 3f;
    public static boolean homesTeleportAllowedFromEnemyTerritory = true;
    public static boolean homesTeleportAllowedFromDifferentWorld = true;
    public static double homesTeleportAllowedEnemyDistance = 32.0;
    public static boolean homesTeleportIgnoreEnemiesIfInOwnTerritory = true;
    public static boolean homesTeleportIgnoreEnemiesIfInNoClaimingWorld = true;
    public static boolean disablePVPBetweenNeutralFactions = false;
    public static boolean disablePVPForFactionlessPlayers = false;
    public static boolean enablePVPAgainstFactionlessInAttackersLand = false;
    public static int noPVPDamageToOthersForXSecondsAfterLogin = 3;
    public static boolean peacefulMembersDisablePowerLoss = true;
    public static boolean permanentFactionsDisableLeaderPromotion = false;
    public static boolean claimsMustBeConnected = false;
    public static boolean claimsCanBeUnconnectedIfOwnedByOtherFaction = true;
    public static int claimsRequireMinFactionMembers = 1;
    public static int claimedLandsMax = 0;
    public static int lineClaimLimit = 5;

    // if someone is doing a radius claim and the process fails to claim land this many times in a row, it will exit
    public static int radiusClaimFailureLimit = 9;
    public static double considerFactionsReallyOfflineAfterXMinutes = 0.0;
    public static int actionDeniedPainAmount = 1;

    // commands which will be prevented if the player is a member of a permanent faction
    public static Set<String> permanentFactionMemberDenyCommands = new LinkedHashSet<>();

    // commands which will be prevented when in claimed territory of another faction
    public static Set<String> territoryNeutralDenyCommands = new LinkedHashSet<>();
    public static Set<String> territoryEnemyDenyCommands = new LinkedHashSet<>();
    public static Set<String> territoryAllyDenyCommands = new LinkedHashSet<>();
    public static Set<String> warzoneDenyCommands = new LinkedHashSet<>();
    public static Set<String> wildernessDenyCommands = new LinkedHashSet<>();
    public static boolean territoryDenyBuild = true;
    public static boolean territoryDenyBuildWhenOffline = true;
    public static boolean territoryPainBuild = false;
    public static boolean territoryPainBuildWhenOffline = false;
    public static boolean territoryDenyUseage = true;
    public static boolean territoryEnemyDenyBuild = true;
    public static boolean territoryEnemyDenyBuildWhenOffline = true;
    public static boolean territoryEnemyPainBuild = false;
    public static boolean territoryEnemyPainBuildWhenOffline = false;
    public static boolean territoryEnemyDenyUseage = true;
    public static boolean territoryAllyDenyBuild = true;
    public static boolean territoryAllyDenyBuildWhenOffline = true;
    public static boolean territoryAllyPainBuild = false;
    public static boolean territoryAllyPainBuildWhenOffline = false;
    public static boolean territoryAllyDenyUseage = true;
    public static boolean territoryTruceDenyBuild = true;
    public static boolean territoryTruceDenyBuildWhenOffline = true;
    public static boolean territoryTrucePainBuild = false;
    public static boolean territoryTrucePainBuildWhenOffline = false;
    public static boolean territoryTruceDenyUseage = true;
    public static boolean territoryBlockCreepers = false;
    public static boolean territoryBlockCreepersWhenOffline = false;
    public static boolean territoryBlockFireballs = false;
    public static boolean territoryBlockFireballsWhenOffline = false;
    public static boolean territoryBlockTNT = false;
    public static boolean territoryBlockTNTWhenOffline = false;
    public static boolean territoryDenyEndermanBlocks = true;
    public static boolean territoryDenyEndermanBlocksWhenOffline = true;
    public static boolean safeZoneDenyBuild = true;
    public static boolean safeZoneDenyUseage = true;
    public static boolean safeZoneBlockTNT = true;
    public static boolean safeZonePreventAllDamageToPlayers = false;
    public static boolean safeZoneDenyEndermanBlocks = true;
    public static boolean warZoneDenyBuild = true;
    public static boolean warZoneDenyUseage = true;
    public static boolean warZoneBlockCreepers = false;
    public static boolean warZoneBlockFireballs = false;
    public static boolean warZoneBlockTNT = true;
    public static boolean warZonePowerLoss = true;
    public static boolean warZoneFriendlyFire = false;
    public static boolean warZoneDenyEndermanBlocks = true;
    public static boolean wildernessDenyBuild = false;
    public static boolean wildernessDenyUseage = false;
    public static boolean wildernessBlockCreepers = false;
    public static boolean wildernessBlockFireballs = false;
    public static boolean wildernessBlockTNT = false;
    public static boolean wildernessPowerLoss = true;
    public static boolean wildernessDenyEndermanBlocks = false;

    // for claimed areas where further faction-member ownership can be defined
    public static boolean ownedAreasEnabled = true;
    public static int ownedAreasLimitPerFaction = 0;
    public static boolean ownedAreasModeratorsCanSet = false;
    public static boolean ownedAreaModeratorsBypass = true;
    public static boolean ownedAreaDenyBuild = true;
    public static boolean ownedAreaPainBuild = false;
    public static boolean ownedMessageOnBorder = true;
    public static boolean ownedMessageInsideTerritory = true;
    public static boolean ownedMessageByChunk = false;
    public static boolean pistonProtectionThroughDenyBuild = true;
    public static Set<Material> territoryDenyUseageMaterials = new HashSet<>();
    public static Set<Material> territoryDenyUseageMaterialsWhenOffline = new HashSet<>();
    public static transient Set<EntityType> safeZoneNerfedCreatureTypes = new HashSet<>();
    public static boolean sendFactionChangeMessage = true;

    /// <summary>
    /// This defines a set of materials which should always be allowed to use, regardless of factions permissions.
    /// Useful for HCF features.
    /// </summary>
    public static Set<Material> territoryBypasssProtectedMaterials = EnumSet.noneOf(Material.class);
    public static Set<Material> territoryCancelAndAllowItemUseMaterial = new HashSet<>();
    public static Set<Material> territoryDenySwitchMaterials = new HashSet<>();

    // mainly for other plugins/mods that use a fake player to take actions, which shouldn't be subject to our protections
    public static Set<String> playersWhoBypassAllProtection = new LinkedHashSet<>();

    public static Set<String> worldsNoClaiming = new LinkedHashSet<>();
    public static Set<String> worldsNoPowerLoss = new LinkedHashSet<>();
    public static Set<String> worldsIgnorePvP = new LinkedHashSet<>();
    public static Set<String> worldsNoWildernessProtection = new LinkedHashSet<>();


    public static Map<PermissableAction, Access> defaultPermsLeader = new HashMap<>();
    public static Map<PermissableAction, Access> defaultPermsColeader = new HashMap<>();
    public static Map<PermissableAction, Access> defaultPermsModerator = new HashMap<>();
    public static Map<PermissableAction, Access> defaultPermsMember = new HashMap<>();
    public static Map<PermissableAction, Access> defaultPermsRecruit = new HashMap<>();
    public static Map<PermissableAction, Access> defaultPermsAlly = new HashMap<>();
    public static Map<PermissableAction, Access> defaultPermsTruce = new HashMap<>();
    public static HashSet<PermissableAction> lockedPermissions = new HashSet<>();

    // faction-<factionId>
    public static int defaultMaxVaults = 0;

    // Taller and wider for "bigger f map"
    public static int mapHeight = 17;
    public static int mapWidth = 49;

//    public static char[] mapKeyChrs = "\u2726\u2734\u2735\u2777\u2778\u2779\u277a\u277b\u277c\u277d\u277e\u277f".toCharArray();
    public static transient char[] mapKeyChrs = "\\/#$%=&^ABCDEFGHJKLMNOPQRSTUVWXYZ1234567890abcdeghjmnopqrsuvwxyz?".toCharArray();

    public static boolean showFactionTerrtioryChangeMessage = true;

    // Default Faction Permission Settings.
    public static boolean useLockedPermissions = false;

    // -------------------------------------------- //
    // Persistance
    // -------------------------------------------- //

    static {
        baseCommandAliases.add("f");

        territoryEnemyDenyCommands.add("home");
        territoryEnemyDenyCommands.add("sethome");
        territoryEnemyDenyCommands.add("spawn");
        territoryEnemyDenyCommands.add("tpahere");
        territoryEnemyDenyCommands.add("tpaccept");
        territoryEnemyDenyCommands.add("tpa");

        territoryDenySwitchMaterials.add(XMaterial.ACACIA_FENCE_GATE.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.BIRCH_FENCE_GATE.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.DARK_OAK_FENCE_GATE.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.JUNGLE_FENCE_GATE.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.OAK_FENCE_GATE.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.SPRUCE_FENCE_GATE.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.ACACIA_DOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.BIRCH_DOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.DARK_OAK_DOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.JUNGLE_DOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.OAK_DOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.SPRUCE_DOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.DISPENSER.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.ACACIA_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.BIRCH_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.DARK_OAK_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.JUNGLE_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.OAK_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.DROPPER.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.HOPPER.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.ITEM_FRAME.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.ACACIA_TRAPDOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.BIRCH_TRAPDOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.DARK_OAK_TRAPDOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.JUNGLE_TRAPDOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.OAK_TRAPDOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.SPRUCE_TRAPDOOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.LEVER.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.COMPARATOR.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.REPEATER.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.ACACIA_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.BIRCH_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.DARK_OAK_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.JUNGLE_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.OAK_BUTTON.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.SPRUCE_BUTTON.parseMaterial());

        territoryDenySwitchMaterials.add(XMaterial.PURPLE_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.WHITE_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.MAGENTA_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.LIGHT_BLUE_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.CYAN_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.BLUE_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.BROWN_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.ORANGE_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.GREEN_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.RED_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.BLACK_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.GRAY_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.LIME_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.LIGHT_GRAY_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.PINK_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.YELLOW_SHULKER_BOX.parseMaterial());
        territoryDenySwitchMaterials.add(XMaterial.SHULKER_BOX.parseMaterial());

        territoryCancelAndAllowItemUseMaterial.add(XMaterial.GOLDEN_APPLE.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.APPLE.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.ENCHANTED_GOLDEN_APPLE.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.COOKED_BEEF.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.COOKED_MUTTON.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.COOKED_CHICKEN.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.COOKED_COD.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.COOKED_PORKCHOP.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.COOKED_RABBIT.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.COOKED_SALMON.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.ENDER_PEARL.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.POTION.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.SPLASH_POTION.parseMaterial());
        territoryCancelAndAllowItemUseMaterial.add(XMaterial.CREEPER_SPAWN_EGG.parseMaterial());

        // Config is not loading if value is empty ???
        territoryBypasssProtectedMaterials.add(XMaterial.COOKIE.parseMaterial());
        territoryBypasssProtectedMaterials.add(XMaterial.CREEPER_SPAWN_EGG.parseMaterial());
        territoryBypasssProtectedMaterials.add(XMaterial.POTATO.parseMaterial());

        territoryDenyUseageMaterials.add(XMaterial.FIRE_CHARGE.parseMaterial());
        territoryDenyUseageMaterials.add(XMaterial.FLINT_AND_STEEL.parseMaterial());
        territoryDenyUseageMaterials.add(XMaterial.BUCKET.parseMaterial());
        territoryDenyUseageMaterials.add(XMaterial.WATER_BUCKET.parseMaterial());
        territoryDenyUseageMaterials.add(XMaterial.LAVA_BUCKET.parseMaterial());
        territoryDenyUseageMaterials.add(XMaterial.ARMOR_STAND.parseMaterial());



        territoryDenyUseageMaterialsWhenOffline.add(XMaterial.FIRE_CHARGE.parseMaterial());
        territoryDenyUseageMaterialsWhenOffline.add(XMaterial.FLINT_AND_STEEL.parseMaterial());
        territoryDenyUseageMaterialsWhenOffline.add(XMaterial.BUCKET.parseMaterial());
        territoryDenyUseageMaterialsWhenOffline.add(XMaterial.WATER_BUCKET.parseMaterial());
        territoryDenyUseageMaterialsWhenOffline.add(XMaterial.LAVA_BUCKET.parseMaterial());
        territoryDenyUseageMaterialsWhenOffline.add(XMaterial.ARMOR_STAND.parseMaterial());
        safeZoneNerfedCreatureTypes.add(EntityType.BLAZE);
        safeZoneNerfedCreatureTypes.add(EntityType.CAVE_SPIDER);
        safeZoneNerfedCreatureTypes.add(EntityType.CREEPER);
        safeZoneNerfedCreatureTypes.add(EntityType.ENDER_DRAGON);
        safeZoneNerfedCreatureTypes.add(EntityType.ENDERMAN);
        safeZoneNerfedCreatureTypes.add(EntityType.GHAST);
        safeZoneNerfedCreatureTypes.add(EntityType.MAGMA_CUBE);
//        safeZoneNerfedCreatureTypes.add(EntityType.PIG_ZOMBIE);
        safeZoneNerfedCreatureTypes.add(EntityType.SILVERFISH);
        safeZoneNerfedCreatureTypes.add(EntityType.SKELETON);
        safeZoneNerfedCreatureTypes.add(EntityType.SPIDER);
        safeZoneNerfedCreatureTypes.add(EntityType.SLIME);
        safeZoneNerfedCreatureTypes.add(EntityType.WITCH);
        safeZoneNerfedCreatureTypes.add(EntityType.WITHER);
        safeZoneNerfedCreatureTypes.add(EntityType.ZOMBIE);

        // Loading the default faction permissions

        for (PermissableAction action : PermissableAction.values()) {
            defaultPermsLeader.put(action, Access.ALLOW);
            defaultPermsColeader.put(action, Access.ALLOW);
            defaultPermsModerator.put(action, Access.ALLOW);
            defaultPermsMember.put(action, Access.DENY);
            defaultPermsRecruit.put(action, Access.DENY);
            defaultPermsAlly.put(action, Access.DENY);
            defaultPermsTruce.put(action, Access.DENY);
        }
    }


    public static void load() {
        FactionsPlugin.getInstance().getPersist().loadOrSaveDefault(i, Conf.class, "conf");
    }

    public static void save() {
        save(true);
    }

    public static void save(boolean sync) {
        FactionsPlugin.getInstance().getPersist().save(i, sync);
    }

}
