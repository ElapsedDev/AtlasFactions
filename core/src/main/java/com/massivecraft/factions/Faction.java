package com.massivecraft.factions;

import com.massivecraft.factions.structure.FactionPhase;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.structure.FactionStrikeInfo;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.event.FactionDisbandEvent.PlayerDisbandReason;
import com.massivecraft.factions.integration.economy.EconomyParticipator;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.Permissable;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.FactionBanInfo;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.relation.RelationParticipator;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.modules.upgrades.FactionUpgrade;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public interface Faction extends EconomyParticipator {

    // Faction Top Related Methods
    void setValue(double value);

    double getValue();
    // --------------------------

    // Mission Related Methods
    MissionType getMissionType();

    Mission getMissionStatus();

    void setMissionType(MissionType type);

    void setMissionStatus(Mission mission);
    // --------------------------

    // Raid Timer Methods
    String getRaiderID();

    String getRaideeID();

    long getPreviousRaid();

    void setPreviousRaid(long time);

    FactionPhase getPhase();

    Faction getRaiding();

    Faction getRaider();

    void setPhase(int phase);

    void setCurrentlyRaiding(boolean value);

    void setRaiding(Faction faction);

    void startRaidTimer(Faction raider);

    void endRaidTimer();

    long getRaidTimer();

    boolean isCurrentlyRaiding();

    boolean isRaidTimerActive();

    void resetRaidTimerStart();
    // --------------------------

    // Shield Related Methods
    Region getBaseRegion();

    void clearBaseRegion();

    void setShieldActive(boolean value);

    void setBaseRegion(Region region);

    boolean isInsideBaseRegion(FLocation location);

    boolean isShieldActive();

    void refreshShield();

    boolean isBetweenShieldTime(int time);

    int getShieldStart();

    int getShieldEnd();

    long getShieldCreation();

    void setShieldStart(int time);

    void setShieldEnd(int time);

    void setShieldCreation(long time);

    boolean isShieldPending();

    int getPendingShieldStart();

    int getPendingShieldEnd();

    void setPendingShieldStart(int time);

    void setPendingShieldEnd(int time);
    // --------------------------

    // Roster Related Methods
    Map<String, Long> getRoster();

    void setLastRosterKick(long time);

    long getLastRosterKick();

    boolean canRosterKick();
    // --------------------------

    boolean isPeaceful();

    // Disguise Related Methods
    boolean isDisguise();

    void setDisguiseType(String DisguiseType);

    String getDisguiseType();
    // --------------------------

    // Open Status Methods
    boolean getOpen();

    boolean isAltOpen();

    void setOpen(boolean isOpen);

    void setAltOpen(boolean status);
    // --------------------------

    boolean altInvited(FPlayer fplayer);

    void altInvite(FPlayer fplayer);

    boolean addAltPlayer(FPlayer fplayer);

    boolean removeAltPlayer(FPlayer fplayer);

    Set<FPlayer> getAltPlayers();

    Map<String, List<String>> getAnnouncements();

    ConcurrentHashMap<String, FactionWarp> getWarps();

    FactionWarp getWarp(String name);

    void setWarp(String name, FactionWarp warp);

    boolean isWarp(String name);

    boolean hasWarpPassword(String warp);

    boolean isWarpPassword(String warp, String password);

    void setWarpPassword(String warp, String password);

    boolean removeWarp(String name);

    void clearWarps();

    int getMaxVaults();

    void setMaxVaults(int value);

    void addAnnouncement(FPlayer fPlayer, String msg);

    void sendUnreadAnnouncements(FPlayer fPlayer);

    void removeAnnouncements(FPlayer fPlayer);

    Set<String> getInvites();

    String getFocused();

    void setFocused(String setFocused);

    String getId();

    void setId(String id);

    void invite(FPlayer fplayer, FPlayer inviter);

    void deinvite(FPlayer fplayer);

    void setUpgrade(UpgradeType upgrade, int level);

    FactionUpgrade getUpgrade(UpgradeType upgrade);

    boolean isInvited(FPlayer fplayer);

    void ban(FPlayer target, FPlayer banner);

    void unban(FPlayer player);

    boolean isBanned(FPlayer player);

    Set<FactionBanInfo> getBannedPlayers();

    Map<Integer, String> getRulesMap();

    void setRule(int index, String rule);

    void addRule(String rule);

    void removeRule(int index);

    void clearRules();

    void depositTNT(long amt);

    void withdrawTNT(long amt);

    long getTNT();

    void depositExp(long amt);

    void withdrawExp(long amt);

    long getExp();

    void depositMoney(double amt);

    void withdrawMoney(double amt);

    double getBalance();

    Inventory getChestInventory();

    void setChestSize(int chestSize);

    String getRule(int index);

    void addPoints(int amount);

    void subtractPoints(int amount);

    int getPoints();

    boolean isPermanent();

    void setPermanent(boolean isPermanent);

    String getTag();

    void setTag(String str);

    String getTag(String prefix);

    String getTag(Faction otherFaction);

    String getTag(FPlayer otherFplayer);

    String getComparisonTag();

    String getDescription();

    void setDescription(String value);

    boolean hasHome();

    Location getHome();

    void setHome(Location home);

    long getFoundedDate();

    void setFoundedDate(long newDate);

    void confirmValidHome();

    @Override
    String getAccountId();

    Integer getPermanentPower();

    void setPermanentPower(Integer permanentPower);

    boolean hasPermanentPower();

    double getPowerBoost();

    void setPowerBoost(double powerBoost);

    boolean noPvPInTerritory();

    boolean noMonstersInTerritory();

    boolean isNormal();

    boolean isSystemFaction();

    @Deprecated
    boolean isNone();

    boolean isWilderness();

    boolean isSafeZone();

    boolean isWarZone();

    boolean isPlayerFreeType();

    boolean isPowerFrozen();

    /*
     * Faction Strikes
     */
    Set<FactionStrikeInfo> getStrikes();

    void addStrike(FactionStrikeInfo strike);

    void removeStrike(FactionStrikeInfo string);

    void clearStrikes();

    // -----------------------------------
    long getLastDeath();

    void setLastDeath(long time);

    int getKills();

    int getDeaths();

    Access getAccess(Permissable permissable, PermissableAction permissableAction);

    Access getAccess(FPlayer player, PermissableAction permissableAction);

    boolean setPermission(Permissable permissable, PermissableAction permissableAction, Access access);

    void resetPerms();

    void setDefaultPerms();

    void disband(Player disbander);

    void disband(Player disbander, PlayerDisbandReason reason);

    // -------------------------------
    // Relation and relation colors
    // -------------------------------

    Map<Permissable, Map<PermissableAction, Access>> getPermissions();

    @Override
    String describeTo(RelationParticipator that, boolean ucfirst);

    @Override
    String describeTo(RelationParticipator that);

    @Override
    Relation getRelationTo(RelationParticipator rp);

    @Override
    Relation getRelationTo(RelationParticipator rp, boolean ignorePeaceful);

    @Override
    ChatColor getColorTo(RelationParticipator rp);

    Relation getRelationWish(Faction otherFaction);

    void setRelationWish(Faction otherFaction, Relation relation);

    int getRelationCount(Relation relation);

    // ----------------------------------------------//
    // Power
    // ----------------------------------------------//
    double getPower();

    double getPowerMax();

    int getPowerRounded();

    int getPowerMaxRounded();

    int getLandRounded();

    int getLandRoundedInWorld(String worldName);

    // -------------------------------
    // FPlayers
    // -------------------------------

    boolean hasLandInflation();

    // maintain the reference list of FPlayers in this faction
    void refreshFPlayers();

    boolean addFPlayer(FPlayer fplayer);

    boolean removeFPlayer(FPlayer fplayer);

    int getSize();

    Set<FPlayer> getFPlayers();

    Set<FPlayer> getFPlayersWhereOnline(boolean online);

    Set<FPlayer> getFPlayersWhereOnline(boolean online, FPlayer viewer);

    FPlayer getFPlayerAdmin();

    FPlayer getFPlayerLeader();

    ArrayList<FPlayer> getFPlayersWhereRole(Role role);

    ArrayList<Player> getOnlinePlayers();

    // slightly faster check than getOnlinePlayers() if you just want to see if
    // there are any players online
    boolean hasPlayersOnline();

    void memberLoggedOff();

    // used when current leader is about to be removed from the faction;
    // promotes new leader, or disbands faction if no other members left
    void promoteNewLeader();

    void promoteNewLeader(boolean autoLeave);

    Role getDefaultRole();

    void setDefaultRole(Role role);

    // ----------------------------------------------//
    // Ownership of specific claims
    // ----------------------------------------------//

    Map<FLocation, Set<String>> getClaimOwnership();

    void clearAllClaimOwnership();

    void clearClaimOwnership(FLocation loc);

    void clearClaimOwnership(FPlayer player);

    int getCountOfClaimsWithOwners();

    boolean doesLocationHaveOwnersSet(FLocation loc);

    boolean isPlayerInOwnerList(FPlayer player, FLocation loc);

    void setPlayerAsOwner(FPlayer player, FLocation loc);

    void removePlayerAsOwner(FPlayer player, FLocation loc);

    Set<String> getOwnerList(FLocation loc);

    String getOwnerListString(FLocation loc);

    boolean playerHasOwnershipRights(FPlayer fplayer, FLocation loc);

    // ----------------------------------------------//
    // Persistance and entity management
    // ----------------------------------------------//
    void remove();

    Set<FLocation> getAllClaims();

    // Media Related Methods
    void setDiscord(String paypal);

    void setPaypal(String paypal);

    String getPaypal();

    String getDiscord();
    // --------------------------

}
