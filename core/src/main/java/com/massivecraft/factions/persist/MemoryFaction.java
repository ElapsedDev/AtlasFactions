package com.massivecraft.factions.persist;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.config.settings.RewardSettings.Effect;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.event.FPlayerLeaveEvent;
import com.massivecraft.factions.event.FactionDisbandEvent;
import com.massivecraft.factions.event.FactionDisbandEvent.PlayerDisbandReason;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.integration.economy.EconomyParticipator;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.MemberStats;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.modules.competition.RaidReports;
import com.massivecraft.factions.modules.competition.TopHistory;
import com.massivecraft.factions.modules.coordination.Coordination;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.Permissable;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.duties.DutyBoard;
import com.massivecraft.factions.modules.recruitment.Listing;
import com.massivecraft.factions.modules.records.FactionRaidAction;
import com.massivecraft.factions.modules.upgrades.FactionUpgrade;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.relation.RelationParticipator;
import com.massivecraft.factions.relation.RelationUtil;
import com.massivecraft.factions.structure.FactionBanInfo;
import com.massivecraft.factions.structure.FactionChest;
import com.massivecraft.factions.structure.FactionPhase;
import com.massivecraft.factions.structure.FactionStrikeInfo;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.RaidTimer;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.util.MiscUtil;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public abstract class MemoryFaction implements Faction, EconomyParticipator {

    // Gateway capture already holds the bridge lock. It must never wait on the faction registry,
    // which can publish events. Protect just the raid transitions shared by both factions here.
    private static final transient Object RAID_TRANSITIONS = new Object();

    @Getter
    private final transient Map<String, MemberStats> memberStats = new ConcurrentHashMap<>();

    @Getter
    protected transient DefenseChecks defenseChecks = new DefenseChecks();

    @Getter
    protected final transient Coordination coordination = new Coordination();

    @Getter
    protected transient Listing recruitment = new Listing();

    @Getter
    protected transient DutyBoard duties = new DutyBoard();

    @Getter
    protected transient RaidReports raidReports = new RaidReports();

    @Getter
    protected transient TopHistory topHistory = new TopHistory();

    @Getter
    protected transient FactionProgress progress = new FactionProgress();

    // Integer
    @Getter @Setter
    protected double value;
    protected double money;
    protected double powerBoost;
    protected int permanentPower;
    protected int maxVaults;
    protected int points;
    protected transient long lastPlayerLoggedOffTime;
    protected long lastDeath;
    protected long foundedDate;
    protected long tnt;
    protected long exp;
    @Getter @Setter
    protected long lastRosterKick;
    @Getter
    protected long raidTimerStart;
    @Getter @Setter
    protected int shieldStart, shieldEnd, pendingShieldStart, pendingShieldEnd;
    @Getter @Setter
    protected long shieldCreation;
    @Getter @Setter
    protected double raidValue;
    @Getter @Setter
    protected long previousRaid;

    // Strings
    protected String id;
    protected String tag;
    protected String description;
    @Getter @Setter
    protected String paypal;
    protected String player;
    @Getter @Setter
    protected String discord;
    @Getter
    protected String raiderID;
    @Getter
    protected String raideeID;

    // Hash Maps
    protected Map<String, List<String>> announcements = new HashMap<>();
    protected Map<Integer, String> rules = new HashMap<>();
    protected Map<String, Integer> upgrades = new HashMap<>();
    protected Map<String, Relation> relationWish = new HashMap<>();
    protected Map<FLocation, Set<String>> claimOwnership = new ConcurrentHashMap<>();
    protected Map<Permissable, Map<PermissableAction, Access>> permissions = new HashMap<>();
    protected ConcurrentHashMap<String, FactionWarp> warps = new ConcurrentHashMap<>();
    protected LinkedHashMap<String, String> inviteLogs = new LinkedHashMap<>();
    protected Map<String, Long> roster = new HashMap<>();

    // Booleans
    protected boolean permanent;
    protected boolean open;
    @Getter @Setter
    protected boolean altOpen;
    @Setter
    protected boolean shieldActive;
    @Getter
    protected boolean raidTimerActive;
    @Getter
    protected boolean currentlyRaiding;

    // Objects
    protected Location home;
    protected Role defaultRole;
    protected Inventory chest;
    @Getter @Setter
    protected String disguiseType;
    @Setter
    protected int phase;
    @Getter @Setter
    protected MissionType missionType;
    @Getter @Setter
    protected Mission missionStatus;
    @Getter @Setter
    protected volatile Region baseRegion;

    // Hash Sets
    protected transient Set<FPlayer> fplayers = ConcurrentHashMap.newKeySet();
    protected transient Set<FPlayer> alts = ConcurrentHashMap.newKeySet();
    protected Set<String> altinvites = new HashSet<>();
    protected Set<String> invites = new HashSet<>();
    protected Set<FactionBanInfo> bans = new HashSet<>();

    // Arrays
    @Getter
    protected Set<FactionStrikeInfo> strikes = new HashSet<>();

    // -------------------------------------------- //
    // Construct
    // -------------------------------------------- //
    public MemoryFaction() {}

    public MemoryFaction(String id) {
        this.id = id;
        this.open = Conf.newFactionsDefaultOpen;
        this.tag = "???";
        this.description = TL.GENERIC_DEFAULTDESCRIPTION.toString();
        this.lastPlayerLoggedOffTime = 0;
        this.permanent = false;
        this.money = 0.0;
        this.powerBoost = 0.0;
        this.foundedDate = System.currentTimeMillis();
        this.maxVaults = Conf.defaultMaxVaults;
        this.defaultRole = Role.RECRUIT;
        this.points = 0;
        this.tnt = 0;
        this.exp = 0;
        this.value = 0;
        this.shieldActive = false;
        this.shieldStart = -1;
        this.shieldEnd = -1;
        this.pendingShieldStart = -1;
        this.pendingShieldEnd = -1;
        this.lastRosterKick = 0;

        // Setting the upgrades to 0
        for (UpgradeType upgrade : UpgradeType.values()) {
            this.upgrades.put(upgrade.name(), 0);
        }

        resetPerms(); // Reset on new Faction so it has default values.
    }

    public MemoryFaction(MemoryFaction old) {
        id = old.id;
        permanent = old.permanent;
        tag = old.tag;
        description = old.description;
        open = old.open;
        foundedDate = old.foundedDate;
        permanentPower = old.permanentPower;
        home = old.home;
        lastPlayerLoggedOffTime = old.lastPlayerLoggedOffTime;
        money = old.money;
        powerBoost = old.powerBoost;
        relationWish = old.relationWish;
        claimOwnership = old.claimOwnership;
        invites = old.invites;
        announcements = old.announcements;
        defaultRole = Role.NORMAL;
        strikes = old.strikes;
        points = old.getPoints();
        tnt = old.tnt;
        exp = old.exp;
        value = old.value;
        shieldActive = old.isShieldActive();
        shieldStart = old.getShieldStart();
        shieldEnd = old.getShieldEnd();
        pendingShieldStart = old.getPendingShieldStart();
        pendingShieldEnd = old.getPendingShieldEnd();
        baseRegion = old.getBaseRegion();
        lastRosterKick = old.getLastRosterKick();

        // Reset the copied faction to the current permission defaults.
        resetPerms();
    }

    public FactionPhase getPhase() {
        if (raidTimerActive) {
            return RaidTimer.at(AtlasConfig.getInstance().getRaid(), raidTimerStart, GameTime.millis())
                    .map(RaidTimer::getPhase).orElse(null);
        }
        return AtlasConfig.getInstance().getRaid().getPhases().get(phase);
    }

    public boolean canRosterKick() {
        return (GameTime.millis() - lastRosterKick)
                >= AtlasConfig.getInstance().getMenu().getRosterRotationCooldown();
    }

    @Override
    public boolean isShieldActive() {
        return shieldActive && AtlasConfig.getInstance().getMenu().isShieldsEnabled();
    }

    public boolean isShieldPending() {
        return !((GameTime.millis() - shieldCreation)
                >= AtlasConfig.getInstance().getMenu().getShieldPendingTime());
    }

    public boolean isBetweenShieldTime(int time) {

        if (isShieldPending()) {
            if (pendingShieldStart < pendingShieldEnd) {
                return pendingShieldStart <= time && pendingShieldEnd > time;
            } else {
                if (pendingShieldStart >= time && pendingShieldEnd > time) return true;
                return pendingShieldStart <= time;
            }
        } else {
            if (shieldStart < shieldEnd) {
                return shieldStart <= time && shieldEnd > time;
            } else {
                if (shieldStart >= time && shieldEnd > time) return true;
                return shieldStart <= time;
            }
        }

    }

    public void refreshShield() {

        if ((pendingShieldStart == -1 && pendingShieldEnd == -1) && (shieldStart == -1 && shieldEnd == -1)) {
            shieldActive = false;
            return;
        }

        if (isShieldPending()) {
            shieldActive = false;
            return;
        }

        shieldStart = pendingShieldStart;
        shieldEnd = pendingShieldEnd;

        Date date = new Date(GameTime.millis());

        shieldActive = isBetweenShieldTime(date.getHours());
    }

    public RaidReports.Snapshot raidSnapshot(int historyLimit) {
        synchronized (RAID_TRANSITIONS) {
            return new RaidReports.Snapshot(raidTimerActive, RaidReports.activeFor(this), raidReports.recent(historyLimit));
        }
    }

    public void endRaidTimer() {
        synchronized (Factions.getInstance()) {
            if (!raidTimerActive) return;

            Faction raider = getRaider();
            double openingValue = raidValue;
            RaidSettings settings = AtlasConfig.getInstance().getRaid();
            RaidReports.Report completed;
            synchronized (RAID_TRANSITIONS) {
                raidTimerActive = false;
                raidTimerStart = 0;
                previousRaid = GameTime.millis();
                raiderID = null;
                phase = 0;
                raidValue = 0;
                completed = RaidReports.complete(raider, this, previousRaid, settings);
                if (raider == null || raider.isSystemFaction()) return;
                if (getId().equals(raider.getRaideeID())) raider.setCurrentlyRaiding(false);
            }

            if (completed != null && settings.isReportsGateway()) {
                RaidReports.notifyBoth(raider, this, GatewayEvent.RAID_ENDED, completed.getResult());
            }
            FactionRaidAction raidLog = new FactionRaidAction(raider, this, openingValue);
            Records.getInstance().addRecord(raider, FactionAction.RAID, raidLog);
            Records.getInstance().addRecord(this, FactionAction.RAID, raidLog);
        }
    }

    public void startRaidTimer(Faction raider) {
        tryStartRaidTimer(raider);
    }

    /** True only for the caller that committed both sides of the raid. */
    public boolean tryStartRaidTimer(Faction raider) {
        if (isSystemFaction() || raider == null || raider.isSystemFaction() || raider == this) return false;

        // Calculate outside the shared lock. Two regions can be starting raids against
        // different defenders with the same attacker, so commit both links together.
        if (!AtlasConfig.getInstance().getRaid().isEnabled()) return false;
        FactionValue value = AtlasConfig.getInstance().getFactionTop().isEnabled() ? ValueData.get(id) : null;
        double openingValue = value == null || !value.isVerified()
                ? FactionRaidAction.UNAVAILABLE : value.calculate();
        Factions factions = Factions.getInstance();
        synchronized (factions) {
            RaidSettings settings = AtlasConfig.getInstance().getRaid();
            int initialPhase = settings.getDefaultPhase();
            if (!settings.isEnabled() || initialPhase <= 0 || raidTimerActive || raider.isCurrentlyRaiding()
                    || factions.getFactionById(id) != this || factions.getFactionById(raider.getId()) != raider) return false;

            raidValue = value != null && value.isVerified() && ValueData.get(id) == value
                    ? openingValue : FactionRaidAction.UNAVAILABLE;
            synchronized (RAID_TRANSITIONS) {
                raidTimerStart = GameTime.millis();
                raiderID = raider.getId();
                phase = initialPhase;
                raidTimerActive = true;
                if (settings.isReportsEnabled()) raidReports.start(raider, this, raidTimerStart, (long) raidValue);
                raider.setRaiding(this);
                raider.setCurrentlyRaiding(true);
            }
            return true;
        }
    }

    public void resetRaidTimerStart() {
        synchronized (Factions.getInstance()) {
            if (!raidTimerActive) return;
            long now = GameTime.millis();
            RaidSettings settings = AtlasConfig.getInstance().getRaid();
            if (!settings.isEnabled() || !RaidTimer.at(settings, raidTimerStart, now).isPresent()) return;
            raidTimerStart = now;
            phase = settings.getDefaultPhase();
        }
    }

    public void setCurrentlyRaiding(boolean value) {
        this.currentlyRaiding = value;
        if (!value) this.raideeID = null;
    }

    public void setRaiding(Faction faction) {
        this.raideeID = faction.getId();
    }

    public Faction getRaiding() {
        String target = raideeID;
        return target == null ? null : Factions.getInstance().getFactionById(target);
    }

    public Faction getRaider() {
        String attacker = raiderID;
        return attacker == null ? null : Factions.getInstance().getFactionById(attacker);
    }

    public long getRaidTimer() {
        return this.raidTimerStart;
    }

    public boolean isInsideBaseRegion(FLocation fLocation) {
        Region base = baseRegion;
        return base != null && base.isInside(fLocation);
    }

    public void clearBaseRegion() {
        this.baseRegion = null;
    }

    public Map<String, Long> getRoster() {
        return this.roster;
    }

    public boolean isDisguise() {
        return disguiseType != null;
    }

    public Map<String, List<String>> getAnnouncements() {
        return this.announcements;
    }

    public void addAnnouncement(FPlayer fPlayer, String msg) {
        announcements.computeIfAbsent(fPlayer.getId(), ignored -> new ArrayList<>()).add(msg);
    }

    public void sendUnreadAnnouncements(FPlayer fPlayer) {
        String playerId = fPlayer.getId();
        List<String> unreadAnnouncements = announcements.get(playerId);
        if (unreadAnnouncements == null) return;

        TL.COMMAND_ANNOUNCEMENT_TOP.send(fPlayer);
        for (String announcement : unreadAnnouncements) {
            TL.message(fPlayer, announcement);
        }
        TL.COMMAND_ANNOUNCEMENT_BOTTOM.send(fPlayer);
        announcements.remove(playerId);
    }
    public boolean isPeaceful() {
        return false;
    }

    public void removeAnnouncements(FPlayer fPlayer) {
        announcements.remove(fPlayer.getId());
    }

    public ConcurrentHashMap<String, FactionWarp> getWarps() {
        return this.warps;
    }

    public FactionWarp getWarp(String name) {
        return this.warps.get(name);
    }

    public void setWarp(String name, FactionWarp warp) {
        this.warps.put(name, warp);
    }

    public boolean isWarp(String name) {
        return this.warps.containsKey(name);
    }

    public boolean removeWarp(String name) {
        return warps.remove(name) != null;
    }

    public boolean isWarpPassword(String warp, String password) {
        FactionWarp data = getWarp(warp);

        return !data.getPassword().isEmpty() && data.getPassword().equals(password);
    }

    public boolean hasWarpPassword(String warp) {
        return !getWarp(warp).getPassword().isEmpty();
    }

    public void setWarpPassword(String warp, String password) {
        FactionWarp data = getWarp(warp);

        data.setPassword(password);
    }

    public void clearWarps() {
        warps.clear();
    }

    public int getMaxVaults() {
        return this.maxVaults;
    }

    public void setMaxVaults(int value) {
        this.maxVaults = value;
    }

    public String getFocused() {
        return this.player;
    }

    public void setFocused(String fp) {
        this.player = fp;
    }

    public Set<String> getInvites() {
        return invites;
    }

    public Set<String> getAltInvites() {
        return altinvites;
    }


    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public synchronized void invite(FPlayer fplayer, FPlayer inviter) {
        this.invites.add(fplayer.getId());

        this.inviteLogs.put(fplayer.getName(), inviter.getName());
    }

    public synchronized void deinvite(FPlayer fplayer) {
        this.invites.remove(fplayer.getId());
        this.altinvites.remove(fplayer.getId());
    }

    public synchronized boolean isInvited(FPlayer fplayer) {
        return this.invites.contains(fplayer.getId()) || this.altinvites.contains(fplayer.getId());
    }

    public synchronized void altInvite(FPlayer fplayer) {
        this.altinvites.add(fplayer.getId());
    }

    public synchronized boolean altInvited(FPlayer fplayer) {
        return (this.altinvites.contains(fplayer.getId()));
    }

    public synchronized void ban(FPlayer target, FPlayer banner) {
        FactionBanInfo info = new FactionBanInfo(banner.getId(), target.getId(), System.currentTimeMillis());
        this.bans.add(info);
    }


    public synchronized void unban(FPlayer player) {
        Iterator<FactionBanInfo> iter = bans.iterator();
        while (iter.hasNext()) {
            if (iter.next().getBanned().equalsIgnoreCase(player.getId())) {
                iter.remove();
            }
        }
    }

    @Override
    public void disband(Player disbander) {
        disband(disbander, PlayerDisbandReason.PLUGIN);
    }

    @Override
    public void disband(Player disbander, PlayerDisbandReason reason) {

        boolean disbanderIsConsole = disbander == null;
        FPlayer fdisbander = FPlayers.getInstance().getByOfflinePlayer(disbander);

        FactionDisbandEvent disbandEvent = new FactionDisbandEvent(disbander, this.getId(), reason);
        Bukkit.getServer().getPluginManager().callEvent(disbandEvent);
        if (disbandEvent.isCancelled()) {
            return;
        }

        // Send FPlayerLeaveEvent for each player in the faction
        for (FPlayer fplayer : this.getFPlayers()) {
            Bukkit.getServer().getPluginManager().callEvent(
                    new FPlayerLeaveEvent(
                            fplayer,
                            this,
                            FPlayerLeaveEvent.PlayerLeaveReason.DISBAND
                    )
            );
        }

        if (Conf.logFactionDisband) {
            //TODO: Format this correctly and translate.
            TL.print(
                    Level.INFO,
                    "The faction " + this.getTag() + " (" + this.getId()
                            + ") was disbanded by "
                            + (disbanderIsConsole ? "console command" : fdisbander.getName()) + "."
            );
        }

        if (!disbanderIsConsole) {
            // Should we prevent to withdraw money if the faction was just created
            // Give all the faction's money to the disbander
            double amount = this.getBalance();

            if (amount > 0.0) {
                String amountString = EconomyHook.getInstance().format(amount);
                //TODO: Format this correctly and translate
                TL.print(
                        Level.INFO,
                        fdisbander.getName() + " has been given bank holdings of " + amountString
                                + " from disbanding " + this.getTag() + "."
                );
            }
        }

        Factions.getInstance().removeFaction(this.getId());
    }

    public synchronized boolean isBanned(FPlayer player) {
        for (FactionBanInfo info : bans) {
            if (info.getBanned().equalsIgnoreCase(player.getId())) {
                return true;
            }
        }

        return false;
    }

    public Set<FactionBanInfo> getBannedPlayers() {
        return this.bans;
    }

    public String getRule(int index) {
        if (rules.size() == 0) return null;
        return rules.get(index);
    }

    public Map<Integer, String> getRulesMap() {
        return rules;
    }

    public void setRule(int index, String rule) {
        rules.put(index, rule);
    }

    public void removeRule(int index) {
        Map<Integer, String> newRule = rules;
        newRule.remove(index);
        rules = newRule;
    }

    public synchronized void depositTNT(long amt) {
        tnt += amt;
    }

    public synchronized void withdrawTNT(long amt) {
        tnt -= amt;
    }

    public synchronized long getTNT() {
        return tnt;
    }

    public void depositExp(long amt) {
        this.exp += amt;
    }

    public void withdrawExp(long amt) {
        this.exp -= amt;
    }

    public long getExp() {
        return this.exp;
    }

    public void depositMoney(double amt) {
        this.money += amt;
    }

    public void withdrawMoney(double amt) {
        this.money -= amt;
    }

    public double getBalance() {
        return this.money;
    }

    public synchronized FactionUpgrade getUpgrade(UpgradeType upgrade) {
        FactionUpgrade base = AtlasConfig.getInstance()
                .getUpgrade()
                .getUpgrades()
                .get(upgrade)
                .get(this.upgrades.get(upgrade.name()));
        if (upgrade != UpgradeType.WARPS || base == null) return base;
        int extra = Progression.bonus(this, Effect.WARPS);
        if (extra == 0) return base;
        int capacity = (int) Math.min(Integer.MAX_VALUE, (long) base.getExpansion() + extra);
        return new FactionUpgrade(base.getLevel(), capacity, base.getCost());
    }

    @Override
    public Inventory getChestInventory() {
        // Keep a single shared inventory until the last viewer closes it after a rename or reload.
        if (chest != null && !chest.getViewers().isEmpty()) return chest;

        int size = getChestSize();
        String title = FactionChest.titleFor(this);
        if (chest == null || chest.getSize() != size || !(chest.getHolder() instanceof FactionChest)
                || !title.equals(((FactionChest) chest.getHolder()).getTitle())) {
            replaceChest(size, title);
        }
        return chest;
    }

    private int getChestSize() {
        return getUpgrade(UpgradeType.CHEST_STORAGE).getExpansion() * 9;
    }

    @Override
    public void setChestSize(int chestSize) {
        replaceChest(chestSize, FactionChest.titleFor(this));
    }

    private void replaceChest(int size, String title) {
        Inventory replacement = new FactionChest(this, size, title).getInventory();
        if (chest != null) replacement.setContents(chest.getContents());
        chest = replacement;
    }


    public synchronized void setUpgrade(UpgradeType upgrade, int level) {
        upgrades.put(upgrade.toString(), level);
    }


    public void clearRules() {
        rules.clear();
    }

    public void addRule(String rule) {
        rules.put(rules.size(), rule);
    }

    public boolean getOpen() {
        return open;
    }

    public void setOpen(boolean isOpen) {
        open = isOpen;
    }

    public boolean isPermanent() {
        return permanent || !this.isNormal();
    }

    public void setPermanent(boolean isPermanent) {
        permanent = isPermanent;
    }

    public String getTag() {
        return this.tag;
    }

    public void setTag(String str) {
        if (Conf.factionTagForceUpperCase) {
            str = str.toUpperCase();
        }
        this.tag = str;
    }

    public String getTag(String prefix) {
        return prefix + this.tag;
    }

    public String getTag(Faction otherFaction) {
        if (otherFaction == null) {
            return getTag();
        }
        return this.getTag(this.getColorTo(otherFaction).toString());
    }

    public String getTag(FPlayer otherFplayer) {
        if (otherFplayer == null) {
            return getTag();
        }
        return this.getTag(this.getColorTo(otherFplayer).toString());
    }

    public String getComparisonTag() {
        return MiscUtil.getComparisonString(this.tag);
    }

    public String getDescription() {
        return this.description;
    }

    public void setDescription(String value) {
        this.description = value;
    }

    public boolean hasHome() {
        return this.getHome() != null;
    }

    public Location getHome() {
        confirmValidHome();
        return this.home;
    }

    public void setHome(Location home) {
        this.home = home;
    }

    public long getFoundedDate() {
        if (this.foundedDate == 0) {
            setFoundedDate(System.currentTimeMillis());
        }
        return this.foundedDate;
    }

    public void setFoundedDate(long newDate) {
        this.foundedDate = newDate;
    }

    public void confirmValidHome() {
        if (!Conf.homesMustBeInClaimedTerritory
                || this.home == null
                || Board.getInstance().getFactionAt(new FLocation(this.home)) == this) {
            return;
        }

        this.home = null;
    }

    public String getAccountId() {
        String aid = "faction-" + this.getId();

        // We need to override the default money given to players.
        if (!EconomyHook.getInstance().hasAccount(aid)) {
            EconomyHook.getInstance().setBalance(aid, 0);
        }

        return aid;
    }

    public Integer getPermanentPower() {
        return this.permanentPower;
    }

    public void setPermanentPower(Integer permanentPower) {
        this.permanentPower = permanentPower;
    }

    public boolean hasPermanentPower() {
        return this.permanentPower != 0;
    }

    public double getPowerBoost() {
        return this.powerBoost;
    }

    public void setPowerBoost(double powerBoost) {
        this.powerBoost = powerBoost;
    }

    public boolean isPowerFrozen() {
        int freezeSeconds = AtlasConfig.getInstance().getFaction().getPowerFreezeSeconds();
        return freezeSeconds != 0 && GameTime.millis() - lastDeath < freezeSeconds * 1000;

    }

    public void addStrike(FactionStrikeInfo strike) {
        this.strikes.add(strike);
    }

    public void removeStrike(FactionStrikeInfo strike) {
        this.strikes.remove(strike);
    }

    public void clearStrikes() {
        this.strikes.clear();
    }

    public long getLastDeath() {
        return this.lastDeath;
    }

    public void setLastDeath(long time) {
        this.lastDeath = time;
    }

    public synchronized int getPoints() {
        return this.points;
    }

    public synchronized void setPoints(int amount) {
        this.points = amount;
    }

    public synchronized void addPoints(int amount) {
        points = boundedPoints((long) points + amount);
    }

    public synchronized void subtractPoints(int amount) {
        points = boundedPoints((long) points - amount);
    }

    private static int boundedPoints(long balance) {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, balance));
    }

    // -------------------------------------------- //
    // F Permissions stuff
    // -------------------------------------------- //

    public int getKills() {
        int kills = 0;
        for (FPlayer fp : getFPlayers()) {
            kills += fp.getKills();
        }

        return kills;
    }

    public int getDeaths() {
        int deaths = 0;
        for (FPlayer fp : getFPlayers()) {
            deaths += fp.getDeaths();
        }

        return deaths;
    }

    public Access getAccess(Permissable permissable, PermissableAction permissableAction) {
        if (permissable == null || permissableAction == null) {
            return Access.DENY;
        }

        Map<PermissableAction, Access> accessMap = permissions.get(permissable);
        if (accessMap == null) return Access.DENY;

        Access access = accessMap.get(permissableAction);
        if (access != null || accessMap.containsKey(permissableAction)) return access;

        return Access.DENY;
    }

    /**
     * Get the Access of a player. Will use player's Role if they are a faction member. Otherwise, uses their Relation.
     *
     * @param player
     * @param permissableAction
     * @return
     */
    public Access getAccess(FPlayer player, PermissableAction permissableAction) {
        if (player == null || permissableAction == null) {
            return Access.DENY;
        }

        if (getRelationTo(player.getFaction()) == Relation.ENEMY) {
            return Access.DENY;
        }

        if (player.getRole() == Role.LEADER && player.getFactionId().equalsIgnoreCase(this.id)) {
            return Access.ALLOW;
        }

        Permissable perm;

        if (player.getFaction() == this) {
            perm = player.getRole();
        } else {
            perm = player.getFaction().getRelationTo(this);
        }

        Map<PermissableAction, Access> accessMap;

        try {
            accessMap = permissions.get(perm);
        } catch (Exception exception) {
            resetPerms();
            accessMap = permissions.get(perm);
            FactionsPlugin.getInstance().getLogger().log(
                    Level.WARNING,
                    "Unable to read permission " + permissableAction.name()
                            + " for faction " + id + " and player " + player.getId()
                            + ". Permission defaults were restored.",
                    exception
            );
        }

        if (accessMap == null) return Access.DENY;

        Access access = accessMap.get(permissableAction);
        if (access != null || accessMap.containsKey(permissableAction)) return access;

        return Access.DENY;
    }

    public boolean setPermission(Permissable permissable, PermissableAction permissableAction, Access access) {
        if (Conf.useLockedPermissions && Conf.lockedPermissions.contains(permissableAction)) return false;
        Map<PermissableAction, Access> accessMap = permissions.get(permissable);
        if (accessMap == null) {
            accessMap = new HashMap<>();
            permissions.put(permissable, accessMap);
        }
        accessMap.put(permissableAction, access);
        return true;
    }

    public void resetPerms() {
        if (!permissions.isEmpty()) {
            TL.print(Level.WARNING, "Resetting permissions for Faction: " + this.tag);
        }

        permissions.clear();

        // First populate a map with undefined as the permission for each action.
        for (Permissable relation : Relation.values()) {
            if (Relation.MEMBER == relation || Relation.ENEMY == relation || relation == Relation.NEUTRAL) continue;
            permissions.put(relation, new HashMap<>(relation.getDefaultActions()));
        }

        // And each role.
        for (Permissable relation : Role.values()) {
            if (relation != Role.LEADER) {
                permissions.put(relation, new HashMap<>(relation.getDefaultActions()));
            }
        }
    }


    /**
     * Read only map of Permissions.
     *
     * @return
     */
    public Map<Permissable, Map<PermissableAction, Access>> getPermissions() {
        return Collections.unmodifiableMap(permissions);
    }

    public Role getDefaultRole() {
        return this.defaultRole;
    }

    public void setDefaultRole(Role role) {
        this.defaultRole = role;
    }

    // -------------------------------------------- //
    // Extra Getters And Setters
    // -------------------------------------------- //
    public boolean noPvPInTerritory() {
        return isSafeZone();
    }

    public boolean noMonstersInTerritory() {
        return isSafeZone();
    }

    // -------------------------------
    // Understand the types
    // -------------------------------

    public boolean isNormal() {
        return !(this.isWilderness() || this.isSafeZone() || this.isWarZone());
    }

    public boolean isNone() {
        return this.getId().equals("0");
    }

    public boolean isWilderness() {
        return this.getId().equals("0");
    }

    public boolean isSafeZone() {
        return this.getId().equals("-1");
    }

    public boolean isWarZone() {
        return this.getId().equals("-2");
    }

    public boolean isSystemFaction() {
        return this.isSafeZone() || this.isWarZone() || this.isWilderness();
    }

    public boolean isPlayerFreeType() {
        return this.isSafeZone() || this.isWarZone();
    }

    // -------------------------------
    // Relation and relation colors
    // -------------------------------

    @Override
    public String describeTo(RelationParticipator that, boolean ucfirst) {
        return RelationUtil.describeThatToMe(this, that, ucfirst);
    }

    @Override
    public String describeTo(RelationParticipator that) {
        return RelationUtil.describeThatToMe(this, that);
    }

    @Override
    public Relation getRelationTo(RelationParticipator rp) {
        return RelationUtil.getRelationTo(this, rp);
    }

    @Override
    public Relation getRelationTo(RelationParticipator rp, boolean ignorePeaceful) {
        return RelationUtil.getRelationTo(this, rp, ignorePeaceful);
    }

    @Override
    public ChatColor getColorTo(RelationParticipator rp) {
        return RelationUtil.getColorOfThatToMe(this, rp);
    }

    public Relation getRelationWish(Faction otherFaction) {
        String factionId = otherFaction.getId();
        Relation relation = this.relationWish.get(factionId);
        if (relation != null || this.relationWish.containsKey(factionId)) return relation;

        return Relation.fromString(
                AtlasConfig.getInstance().getFaction().getDefaultRelation()
        );
    }

    public void setRelationWish(Faction otherFaction, Relation relation) {
        // An absent wish uses the configured default, which can be hostile.
        this.relationWish.put(otherFaction.getId(), relation);
    }

    public int getRelationCount(Relation relation) {
        int count = 0;
        for (Faction faction : Factions.getInstance().getAllFactions()) {
            if (faction.getRelationTo(this) == relation) {
                count++;
            }
        }
        return count;
    }

    // ----------------------------------------------//
    // Power
    // ----------------------------------------------//
    public double getPower() {
        if (this.hasPermanentPower()) return this.getPermanentPower();

        double ret = 0;
        for (FPlayer fplayer : fplayers) ret += fplayer.getPower();
        for (FPlayer fplayer : alts) ret += fplayer.getPower();

        if (Conf.powerFactionMax > 0 && ret > Conf.powerFactionMax) {
            ret = Conf.powerFactionMax;
        }
        return ret + this.powerBoost;
    }

    public double getPowerMax() {
        if (this.hasPermanentPower()) {
            return this.getPermanentPower();
        }

        double ret = 0;
        for (FPlayer fplayer : fplayers) {
            ret += fplayer.getPowerMax();
        }
        for (FPlayer fplayer : alts) {
            ret += fplayer.getPowerMax();
        }
        if (Conf.powerFactionMax > 0 && ret > Conf.powerFactionMax) {
            ret = Conf.powerFactionMax;
        }
        return ret + this.powerBoost;
    }

    public int getPowerRounded() {
        return (int) Math.round(this.getPower());
    }

    public int getPowerMaxRounded() {
        return (int) Math.round(this.getPowerMax());
    }

    public int getLandRounded() {
        return Board.getInstance().getFactionCoordCount(this);
    }

    public int getLandRoundedInWorld(String worldName) {
        return Board.getInstance().getFactionCoordCountInWorld(this, worldName);
    }

    public boolean hasLandInflation() {
        return this.getLandRounded() > this.getPowerRounded();
    }

    // -------------------------------
    // FPlayers
    // -------------------------------

    // maintain the reference list of FPlayers in this faction
    public void refreshFPlayers() {
        fplayers.clear();
        alts.clear();
        if (this.isPlayerFreeType()) {
            return;
        }

        for (FPlayer fplayer : FPlayers.getInstance().getAllFPlayers()) {
            if (fplayer.getFactionId().equalsIgnoreCase(id)) {
                if (fplayer.isAlt()) {
                    alts.add(fplayer);
                } else {
                    fplayers.add(fplayer);
                }
            }
        }
        if (!duties.empty()) {
            Set<String> current = new HashSet<>();
            for (FPlayer member : fplayers) current.add(member.getId());
            duties.reconcile(current, GameTime.millis());
        }
    }

    public boolean addFPlayer(FPlayer fplayer) {
        return !this.isPlayerFreeType() && fplayers.add(fplayer);
    }

    public boolean removeFPlayer(FPlayer fplayer) {
        return !this.isPlayerFreeType() && fplayers.remove(fplayer);
    }

    public boolean addAltPlayer(FPlayer fplayer) {
        return !this.isPlayerFreeType() && alts.add(fplayer);
    }

    public boolean removeAltPlayer(FPlayer fplayer) {
        return !this.isPlayerFreeType() && alts.remove(fplayer);
    }

    public int getSize() {
        return fplayers.size(); // + alts.size();
    }

    public Set<FPlayer> getFPlayers() {
        // return a shallow copy of the FPlayer list, to prevent tampering and
        // concurrency issues
        return new HashSet<>(fplayers);
    }

    public Set<FPlayer> getAltPlayers() {
        // return a shallow copy of the FPlayer list, to prevent tampering and
        // concurrency issues
        return new HashSet<>(alts);
    }


    public Set<FPlayer> getFPlayersWhereOnline(boolean online) {
        Set<FPlayer> ret = new HashSet<>();

        for (FPlayer fplayer : fplayers) {
            if (fplayer.isOnline() == online) {
                ret.add(fplayer);
            }
        }

        for (FPlayer fPlayer : alts) {
            if (fPlayer.isOnline() == online) {
                ret.add(fPlayer);
            }
        }


        return ret;
    }

    public Set<FPlayer> getFPlayersWhereOnline(boolean online, FPlayer viewer) {
        Set<FPlayer> ret = new HashSet<>();
        if (!this.isNormal()) return ret;

        Player viewerPlayer = viewer == null ? null : viewer.getPlayer();

        for (FPlayer viewed : fplayers) {
            if (viewed.isOnline() != online) continue;
            if (!online) {
                ret.add(viewed);
                continue;
            }

            Player viewedPlayer = viewed.getPlayer();
            if (viewedPlayer != null && (viewerPlayer == null || viewerPlayer.canSee(viewedPlayer))) {
                ret.add(viewed);
            }
        }

        return ret;
    }


    public FPlayer getFPlayerAdmin() {
        if (!this.isNormal()) {
            return null;
        }

        for (FPlayer fplayer : fplayers) {
            if (fplayer.getRole() == Role.LEADER) {
                return fplayer;
            }
        }

        return null;
    }

    public FPlayer getFPlayerLeader() {
        return getFPlayerAdmin();
    }

    public ArrayList<FPlayer> getFPlayersWhereRole(Role role) {
        ArrayList<FPlayer> ret = new ArrayList<>();
        if (!this.isNormal()) {
            return ret;
        }

        for (FPlayer fplayer : fplayers) {
            if (fplayer.getRole() == role) {
                ret.add(fplayer);
            }
        }

        return ret;
    }

    public ArrayList<Player> getOnlinePlayers() {
        ArrayList<Player> ret = new ArrayList<>();
        if (this.isPlayerFreeType()) {
            return ret;
        }

        for (Player player : FactionsPlugin.getInstance().getServer().getOnlinePlayers()) {
            FPlayer fplayer = FPlayers.getInstance().getByPlayer(player);
            if (fplayer.getFaction() == this && !fplayer.isAlt()) {
                ret.add(player);
            }
        }

        return ret;
    }

    // slightly faster check than getOnlinePlayers() if you just want to see if
    // there are any players online
    public boolean hasPlayersOnline() {
        // only real factions can have players online, not safe zone / war zone
        if (this.isPlayerFreeType()) {
            return false;
        }

        for (Player player : FactionsPlugin.getInstance().getServer().getOnlinePlayers()) {
            FPlayer fplayer = FPlayers.getInstance().getByPlayer(player);
            if (fplayer != null && fplayer.getFaction() == this) {
                return true;
            }
        }

        // even if all players are technically logged off, maybe someone was on
        // recently enough to not consider them officially offline yet
        return Conf.considerFactionsReallyOfflineAfterXMinutes > 0
                && GameTime.millis() < lastPlayerLoggedOffTime
                + (Conf.considerFactionsReallyOfflineAfterXMinutes * 60000);
    }

    public void memberLoggedOff() {
        if (this.isNormal()) {
            lastPlayerLoggedOffTime = GameTime.millis();
        }
    }

    // used when current leader is about to be removed from the faction;
    // promotes new leader, or disbands faction if no other members left
    @Override
    public void promoteNewLeader() {
        promoteNewLeader(false);
    }

    @Override
    public void promoteNewLeader(boolean autoLeave) {
        if (!this.isNormal()) {
            return;
        }
        if (this.isPermanent() && Conf.permanentFactionsDisableLeaderPromotion) {
            return;
        }

        FPlayer oldLeader = this.getFPlayerAdmin();

        // get list of moderators, or list of normal members if there are no moderators
        ArrayList<FPlayer> replacements = this.getFPlayersWhereRole(Role.MODERATOR);
        if (replacements == null || replacements.isEmpty()) {
            replacements = this.getFPlayersWhereRole(Role.NORMAL);
        }

        // The faction leader is the only member when no replacement exists.
        if (replacements == null || replacements.isEmpty()) {
            if (this.isPermanent()) {
                if (oldLeader != null) {
                    oldLeader.setRole(Role.NORMAL);
                }
                return;
            }

            // no members left and faction isn't permanent, so disband it
            if (Conf.logFactionDisband) {
                TL.print(
                        Level.INFO,
                        "The faction " + this.getTag() + " (" + this.getId()
                                + ") has been disbanded since it has no members left"
                                + (autoLeave ? " and by inactivity" : "") + "."
                );
            }

            for (FPlayer fplayer : FPlayers.getInstance().getOnlinePlayers()) {
                TL.message(
                        fplayer,
                        "The faction <faction> was disbanded.",
                        new Refactor("<faction>", this.getTag(fplayer))
                );
            }

            FactionDisbandEvent disbandEvent = new FactionDisbandEvent(
                    null,
                    getId(),
                    autoLeave ? PlayerDisbandReason.INACTIVITY : PlayerDisbandReason.LEAVE
            );
            Bukkit.getPluginManager().callEvent(disbandEvent);

            Factions.getInstance().removeFaction(getId());
        } else { // promote new faction admin
            if (oldLeader != null) {
                oldLeader.setRole(Role.NORMAL);
            }
            replacements.get(0).setRole(Role.LEADER);
            //TODO: Add a translated leader-promotion message.
            TL.print(
                    Level.INFO,
                    "Faction " + this.getTag() + " (" + this.getId()
                            + ") admin was removed. Replacement admin: "
                            + replacements.get(0).getName()
            );
        }
    }

    // ----------------------------------------------//
    // Ownership of specific claims
    // ----------------------------------------------//

    public Map<FLocation, Set<String>> getClaimOwnership() {
        return claimOwnership;
    }

    public void clearAllClaimOwnership() {
        claimOwnership.clear();
    }

    public void clearClaimOwnership(FLocation loc) {
        claimOwnership.remove(loc);
    }

    public void clearClaimOwnership(FPlayer player) {
        if (id == null || id.isEmpty()) {
            return;
        }

        Set<String> ownerData;

        for (Entry<FLocation, Set<String>> entry : claimOwnership.entrySet()) {
            ownerData = entry.getValue();

            if (ownerData == null) {
                continue;
            }

            ownerData.removeIf(s -> s.equals(player.getId()));

            if (ownerData.isEmpty()) {
                claimOwnership.remove(entry.getKey());
            }
        }
    }

    public int getCountOfClaimsWithOwners() {
        return claimOwnership.isEmpty() ? 0 : claimOwnership.size();
    }

    public boolean doesLocationHaveOwnersSet(FLocation loc) {
        Set<String> ownerData = claimOwnership.get(loc);
        return ownerData != null && !ownerData.isEmpty();
    }

    public boolean isPlayerInOwnerList(FPlayer player, FLocation loc) {
        if (claimOwnership.isEmpty()) {
            return false;
        }
        Set<String> ownerData = claimOwnership.get(loc);
        return ownerData != null && ownerData.contains(player.getId());
    }

    public void setPlayerAsOwner(FPlayer player, FLocation loc) {
        Set<String> ownerData = claimOwnership.get(loc);
        if (ownerData == null) {
            ownerData = new HashSet<>();
        }
        ownerData.add(player.getId());
        claimOwnership.put(loc, ownerData);
    }

    public void removePlayerAsOwner(FPlayer player, FLocation loc) {
        Set<String> ownerData = claimOwnership.get(loc);
        if (ownerData == null) return;

        ownerData.remove(player.getId());
        if (ownerData.isEmpty()) claimOwnership.remove(loc, ownerData);
    }

    public Set<String> getOwnerList(FLocation loc) {
        return claimOwnership.get(loc);
    }

    public String getOwnerListString(FLocation loc) {
        Set<String> ownerData = claimOwnership.get(loc);
        if (ownerData == null || ownerData.isEmpty()) {
            return "";
        }

        StringBuilder ownerList = new StringBuilder();

        for (String anOwnerData : ownerData) {
            if (ownerList.length() > 0) {
                ownerList.append(", ");
            }
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(UUID.fromString(anOwnerData));
            //TODO:TL
            ownerList.append(offlinePlayer != null ? offlinePlayer.getName() : "null player");
        }
        return ownerList.toString();
    }

    public boolean playerHasOwnershipRights(FPlayer fplayer, FLocation loc) {
        // in own faction, with sufficient role or permission to bypass
        // ownership?
        if (fplayer.getFaction() == this
                && (fplayer.getRole().isAtLeast(
                    Conf.ownedAreaModeratorsBypass ? Role.MODERATOR : Role.LEADER
                ) || Permission.OWNERSHIP_BYPASS.has(fplayer.getPlayer()))) {
            return true;
        }

        // make sure claimOwnership is initialized
        if (claimOwnership.isEmpty()) return true;


        // need to check the ownership list, then
        Set<String> ownerData = claimOwnership.get(loc);

        // if no owner list, owner list is empty, or player is in owner list,
        // they're allowed
        return ownerData == null || ownerData.isEmpty() || ownerData.contains(fplayer.getId());
    }

    // ----------------------------------------------//
    // Persistance and entity management
    // ----------------------------------------------//
    public void remove() {
        EconomyHook.getInstance().setBalance(getAccountId(), 0);

        // Clean the board
        ((MemoryBoard) Board.getInstance()).clean(id);

        for (FPlayer fPlayer : fplayers) {
            fPlayer.resetFactionData(false);
        }


        for (FPlayer fPlayer : alts) {
            fPlayer.resetFactionData(false);
        }
    }

    public Set<FLocation> getAllClaims() {
        return Board.getInstance().getAllClaims(this);
    }

    public LinkedHashMap<String, String> getInviteLogs() {
        return inviteLogs;
    }

    public synchronized void setInviteLogs(LinkedHashMap<String, String> inviteLogs) {
        this.inviteLogs = inviteLogs;
    }
}
