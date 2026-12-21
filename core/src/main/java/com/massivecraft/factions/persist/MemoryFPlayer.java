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
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.event.FPlayerLeaveEvent;
import com.massivecraft.factions.event.FPlayerRoleChangeEvent;
import com.massivecraft.factions.event.FPlayerStoppedFlying;
import com.massivecraft.factions.event.FactionDisbandEvent;
import com.massivecraft.factions.event.FactionDisbandEvent.PlayerDisbandReason;
import com.massivecraft.factions.event.PowerRegenEvent;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.gateway.PortalApproval;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.integration.essentials.EssentialsHook;
import com.massivecraft.factions.integration.regions.RegionHook;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.recruitment.Candidate;
import com.massivecraft.factions.modules.recruitment.RecruitmentPrompt;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.relation.RelationParticipator;
import com.massivecraft.factions.relation.RelationUtil;
import com.massivecraft.factions.spi.WarmupScheduler;
import com.massivecraft.factions.structure.ClaimAttempt;
import com.massivecraft.factions.structure.FactionChatMode;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.tasks.FlyControl;
import com.massivecraft.factions.util.WarmUpUtil;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Logged in players always have exactly one FPlayer instance. Logged out players may or may not have an FPlayer
 * instance. They will always have one if they are part of a faction. This is because only players with a faction are
 * saved to disk (in order to not waste disk space).
 * The FPlayer is linked to a minecraft player using the player name.
 * The same instance is always returned for the same player. This means you can use the == operator. No .equals method
 * necessary.
 */

public abstract class MemoryFPlayer implements FPlayer {


    // String
    protected String factionId;
    protected String id;
    protected String name;
    protected transient Candidate candidate = new Candidate();
    @Getter @Setter
    private transient volatile RecruitmentPrompt recruitmentPrompt;
    @Getter
    protected transient volatile PortalApproval portalApproval;


    protected String title;
    protected String enteringPasswordWarp = "";

    // Boolean
    @Getter @Setter
    protected boolean flyParticleEnabled;
    protected boolean ignoreAllianceChat = false;
    protected boolean isFlying = false;
    protected boolean enteringPassword = false;
    @Getter
    private transient volatile WarpPrompt warpPrompt;
    protected boolean isAdminBypassing = false;
    protected boolean spyingChat = false;
    protected boolean inspectMode = false;
    protected boolean willAutoLeave = true;
    protected boolean isAlt = false;
    protected boolean isStealthEnabled = false;
    protected transient boolean mapAutoUpdating;
    protected transient boolean autoSafeZoneEnabled;
    protected transient boolean autoWarZoneEnabled;
    protected transient boolean loginPvpDisabled;
    protected transient boolean shouldTakeFallDamage = true;

    // Double
    protected double power;
    protected double powerBoost;

    // Int
    protected int warmupTask;
    protected int kills, deaths;
    protected int mapHeight = 8; // default to old value

    // Long
    protected long lastPowerUpdateTime;
    protected long lastLoginTime;
    private transient boolean loggedIn;

    // Maps
    protected Map<String, Boolean> settings;
    protected Set<String> ignored;

    // Objects
    @Getter @Setter
    protected Color flyParticle;
    protected Role role;
    protected FactionChatMode chatMode;
    protected WarmUpUtil.Warmup warmup;
    protected transient FLocation lastStoodAt = new FLocation();
    protected transient Faction autoClaimFor;


    public Candidate getCandidate() {
        return candidate;
    }

    // Browsing must never trigger an offline profile lookup.
    public String getRecruitmentName() {
        return name == null ? "" : name;
    }

    public MemoryFPlayer() {
    }

    public MemoryFPlayer(String id) {
        this.id = id;
        this.isAlt = false;
        this.resetFactionData(false);
        this.power = Conf.powerPlayerStarting;
        this.lastPowerUpdateTime = GameTime.millis();
        this.lastLoginTime = GameTime.millis();
        this.mapAutoUpdating = false;
        this.autoClaimFor = null;
        this.autoSafeZoneEnabled = false;
        this.autoWarZoneEnabled = false;
        this.loginPvpDisabled = Conf.noPVPDamageToOthersForXSecondsAfterLogin > 0;
        this.powerBoost = 0.0;
        this.kills = 0;
        this.deaths = 0;
        this.mapHeight = Conf.mapHeight;

        this.settings = new HashMap<>();
        this.ignored = new HashSet<>();

        for (SettingsMenu.FactionSettings setting : SettingsMenu.FactionSettings.values()) {
            this.settings.put(setting.name(), false);
        }

        this.flyParticleEnabled = false;
        this.flyParticle = Color.fromRGB(0, 255, 0);

        if (!Conf.newPlayerStartingFactionID.equals("0") && Factions.getInstance().isValidFactionId(Conf.newPlayerStartingFactionID)) {
            this.factionId = Conf.newPlayerStartingFactionID;
        }
    }

    public MemoryFPlayer(MemoryFPlayer other) {
        this.candidate = other.candidate.copy();
        this.portalApproval = other.portalApproval;
        this.name = other.name;
        this.factionId = other.factionId;
        this.id = other.id;
        this.isAlt = other.isAlt;
        this.power = other.power;
        this.lastLoginTime = other.lastLoginTime;
        this.mapAutoUpdating = other.mapAutoUpdating;
        this.autoClaimFor = other.autoClaimFor;
        this.autoSafeZoneEnabled = other.autoSafeZoneEnabled;
        this.autoWarZoneEnabled = other.autoWarZoneEnabled;
        this.loginPvpDisabled = other.loginPvpDisabled;
        this.powerBoost = other.powerBoost;
        this.role = other.role;
        this.title = other.title;
        this.chatMode = other.chatMode;
        this.spyingChat = other.spyingChat;
        this.lastStoodAt = other.lastStoodAt;
        this.isAdminBypassing = other.isAdminBypassing;
        this.kills = other.kills;
        this.deaths = other.deaths;
        this.mapHeight = Conf.mapHeight;
        this.settings = other.settings;
        this.ignored = other.ignored;

        this.flyParticleEnabled = false;
        this.flyParticle = other.getFlyParticle();
    }

    public boolean isIgnored(String UUID) {
        return this.ignored.contains(UUID);
    }

    public void unignore(String UUID) {
        this.ignored.remove(UUID);
    }

    public void ignore(String UUID) {
        this.ignored.add(UUID);
    }

    public boolean getSetting(SettingsMenu.FactionSettings setting) {
        String settingName = setting.name();
        Boolean enabled = this.settings.get(settingName);

        if (enabled != null) return enabled;

        this.settings.put(settingName, true);
        return true;
    }

    public void toggleSetting(SettingsMenu.FactionSettings setting) {
        this.settings.put(setting.name(), !getSetting(setting));
    }

    public void setPortalApproval(PortalApproval approval) {
        this.portalApproval = approval == null || approval.isEmpty() ? null : approval;
    }

    public boolean isAlt() {
        return isAlt;
    }

    public void setAlt(boolean alt) {
        if (isAlt == alt) return;
        if (hasFaction()) {
            setFaction(getFaction(), alt);
        } else {
            isAlt = alt;
        }
    }

    public boolean isStealthEnabled() {
        return this.isStealthEnabled;
    }

    public void setStealth(boolean stealth) {
        this.isStealthEnabled = stealth;
    }

    public void login() {
        // A configured starting faction is assigned by ID before the first successful login.
        if (hasFaction()) registerInRoster(getFaction());
        loggedIn = true;
        MemberActivity.start(this, AtlasConfig.getInstance().getActivity());
        this.kills = getPlayer().getStatistic(Statistic.PLAYER_KILLS);
        this.deaths = getPlayer().getStatistic(Statistic.DEATHS);
    }

    public void logout() {
        recruitmentPrompt = null;
        loggedIn = false;
        MemberActivity.stop(this);
        this.kills = getPlayer().getStatistic(Statistic.PLAYER_KILLS);
        this.deaths = getPlayer().getStatistic(Statistic.DEATHS);
    }

    public Faction getFaction() {
        if (this.factionId == null) {
            this.factionId = "0";
        }
        return Factions.getInstance().getFactionById(this.factionId);
    }

    public void setFaction(Faction faction, boolean alt) {
        if (loggedIn) MemberActivity.stop(this);
        Faction oldFaction = this.getFaction();
        if (oldFaction != faction || alt) portalApproval = null;
        if (role == Role.LEADER && (oldFaction != faction || alt)) GatewayBridge.leaderDeparted(oldFaction, id);
        if (!isAlt() && (oldFaction != faction || alt)) GatewayBridge.playerDeparted(oldFaction, id);
        if (oldFaction != null) {
            if (this.isAlt()) {
                oldFaction.removeAltPlayer(this);
            }

            oldFaction.removeFPlayer(this);
            if (oldFaction instanceof MemoryFaction && (oldFaction != faction || alt)) {
                ((MemoryFaction) oldFaction).getDuties().leave(id, GameTime.millis());
            }
        }
        synchronized (candidate) {
            recruitmentPrompt = null;
            this.isAlt = alt;
            this.factionId = faction.getId();
            if (faction.isNormal()) candidate.withdrawAll();
        }
        registerInRoster(faction);
        if (oldFaction != faction) {
            GatewayBridge.publish(oldFaction, GatewayEvent.MEMBER_LEFT, name, "");
            GatewayBridge.publish(faction, GatewayEvent.MEMBER_JOINED, name, "");
        }
        if (loggedIn) MemberActivity.start(this, AtlasConfig.getInstance().getActivity());
    }

    private void registerInRoster(Faction faction) {
        if (isAlt) {
            faction.addAltPlayer(this);
        } else {
            faction.addFPlayer(this);
        }
    }

    public String getFactionId() {
        return this.factionId;
    }

    public boolean hasFaction() {
        return Factions.getInstance().isValidFactionId(this.factionId) && !this.factionId.equals("0");
    }

    public Role getRole() {
        // Hack to fix null roles..
        if (role == null) {
            this.role = Role.NORMAL;
        }

        return this.role;
    }

    public void setRole(Role role) {
        changeRole(role, true);
    }

    /** Joining assigns a starting rank, while still firing the cancellable role change event. */
    public static void assignInitialRole(FPlayer player, Role role) {
        if (player instanceof MemoryFPlayer) {
            ((MemoryFPlayer) player).changeRole(role, false);
        } else {
            player.setRole(role);
        }
    }

    private void changeRole(Role role, boolean announce) {
        if (this.role == role) {
            return;
        }

        FPlayerRoleChangeEvent event = new FPlayerRoleChangeEvent(getFaction(), this, role);
        Bukkit.getPluginManager().callEvent(event);

        if (!event.isCancelled()) {
            Role previous = this.role;
            this.role = event.getTo();
            if (previous == Role.LEADER && this.role != previous) {
                if (portalApproval != null) setPortalApproval(portalApproval.withoutLeadership());
                GatewayBridge.leaderDeparted(getFaction(), id);
            }
            if (announce && previous != null && this.role != null && this.role != previous) {
                GatewayEvent change = this.role.value > previous.value ? GatewayEvent.PROMOTED : GatewayEvent.DEMOTED;
                GatewayBridge.publish(getFaction(), change, name, this.role.name());
            }
        }
    }

    public double getPowerBoost() {
        return this.powerBoost;
    }

    public void setPowerBoost(double powerBoost) {
        this.powerBoost = powerBoost;
    }

    public boolean willAutoLeave() {
        return this.willAutoLeave;
    }

    public void setAutoLeave(boolean willLeave) {
        this.willAutoLeave = willLeave;
    }

    public Faction getAutoClaimFor() {
        return autoClaimFor;
    }

    public void setAutoClaimFor(Faction faction) {
        this.autoClaimFor = faction;
        if (this.autoClaimFor != null) {
            // TODO: merge these into same autoclaim
            this.autoSafeZoneEnabled = false;
            this.autoWarZoneEnabled = false;
        }
    }

    public boolean isAutoSafeClaimEnabled() {
        return autoSafeZoneEnabled;
    }

    public void setIsAutoSafeClaimEnabled(boolean enabled) {
        this.autoSafeZoneEnabled = enabled;
        if (enabled) {
            this.autoClaimFor = null;
            this.autoWarZoneEnabled = false;
        }
    }

    public boolean isAutoWarClaimEnabled() {
        return autoWarZoneEnabled;
    }

    public void setIsAutoWarClaimEnabled(boolean enabled) {
        this.autoWarZoneEnabled = enabled;
        if (enabled) {
            this.autoClaimFor = null;
            this.autoSafeZoneEnabled = false;
        }
    }

    public boolean isAdminBypassing() {
        return this.isAdminBypassing;
    }

    public boolean isVanished() {
        return EssentialsHook.getInstance().isVanished(getPlayer());
    }

    public void setIsAdminBypassing(boolean val) {
        this.isAdminBypassing = val;
    }

    public FactionChatMode getChatMode() {
        if (this.factionId.equals("0") || !Conf.factionOnlyChat) {
            this.chatMode = FactionChatMode.PUBLIC;
        }
        return chatMode;
    }

    public void setChatMode(FactionChatMode chatMode) {
        this.chatMode = chatMode;
    }

    public boolean isIgnoreAllianceChat() {
        return ignoreAllianceChat;
    }

    public void setIgnoreAllianceChat(boolean ignore) {
        this.ignoreAllianceChat = ignore;
    }

    public boolean isSpyingChat() {
        return spyingChat;
    }

    public void setSpyingChat(boolean chatSpying) {
        this.spyingChat = chatSpying;
    }

    // -------------------------------------------- //
    // Getters And Setters
    // -------------------------------------------- //

    // FIELD: account
    public String getAccountId() {
        return this.getId();
    }

    public void resetFactionData(boolean doSpoutUpdate) {
        portalApproval = null;
        recruitmentPrompt = null;
        if (loggedIn) MemberActivity.stop(this);
        // clean up any territory ownership in old faction, if there is one
        if (factionId != null && Factions.getInstance().isValidFactionId(this.getFactionId())) {
            Faction currentFaction = this.getFaction();
            if (role == Role.LEADER) GatewayBridge.leaderDeparted(currentFaction, id);
            if (!isAlt()) GatewayBridge.playerDeparted(currentFaction, id);
            if (isAlt()) currentFaction.removeAltPlayer(this);
            currentFaction.removeFPlayer(this);
            if (currentFaction instanceof MemoryFaction) {
                ((MemoryFaction) currentFaction).getDuties().leave(id, GameTime.millis());
            }
            if (currentFaction.isNormal()) {
                currentFaction.clearClaimOwnership(this);
                GatewayBridge.publish(currentFaction, GatewayEvent.MEMBER_LEFT, name, "");
            }
        }

        this.factionId = "0"; // The default neutral faction
        this.chatMode = FactionChatMode.PUBLIC;
        this.role = Role.NORMAL;
        this.title = "";
        this.autoClaimFor = null;
        this.isAlt = false;
    }

    public void resetFactionData() {
        this.resetFactionData(true);
    }

    public long getLastLoginTime() {
        return lastLoginTime;
    }

    public void setLastLoginTime(long lastLoginTime) {
        losePowerFromBeingOffline();
        this.lastLoginTime = lastLoginTime;
        this.lastPowerUpdateTime = lastLoginTime;
        if (Conf.noPVPDamageToOthersForXSecondsAfterLogin > 0) {
            this.loginPvpDisabled = true;
        }
    }

    public boolean isMapAutoUpdating() {
        return mapAutoUpdating;
    }

    public void setMapAutoUpdating(boolean mapAutoUpdating) {
        this.mapAutoUpdating = mapAutoUpdating;
    }

    //----------------------------------------------//
    // Title, Name, Faction Tag and Chat
    //----------------------------------------------//

    // Base:

    public boolean hasLoginPvpDisabled() {
        if (!loginPvpDisabled) {
            return false;
        }
        if (this.lastLoginTime + (Conf.noPVPDamageToOthersForXSecondsAfterLogin * 1000) < GameTime.millis()) {
            this.loginPvpDisabled = false;
            return false;
        }
        return true;
    }

    public FLocation getLastStoodAt() {
        return this.lastStoodAt;
    }

    public void setLastStoodAt(FLocation flocation) {
        this.lastStoodAt = flocation;
    }

    public String getTitle() {
        return this.hasFaction() ? title : TL.NOFACTION_PREFIX.toString();
    }

    public void setTitle(CommandSender sender, String title) {
        // Check if the setter has it.
        if (sender.hasPermission(Permission.TITLE_COLOR.node)) {
            title = ChatColor.translateAlternateColorCodes('&', title);
        }

        this.title = title;
    }

    // Base concatenations:

    public String getName() {
        if (this.name == null) {
            // Older versions of FactionsUUID don't save the name,
            // so `name` will be null the first time it's retrieved
            // after updating
            OfflinePlayer offline = Bukkit.getOfflinePlayer(UUID.fromString(getId()));
            this.name = offline.getName() != null ? offline.getName() : getId();
        }
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTag() {
        return this.hasFaction() ? this.getFaction().getTag() : "";
    }

    // Colored concatenations:
    // These are used in information messages

    public String getNameAndSomething(String something) {
        String ret = this.role.getPrefix();
        if (something.length() > 0) {
            ret += something + " ";
        }
        ret += this.getName();
        return ret;
    }

    public String getNameAndTitle() {
        return this.getNameAndSomething(this.getTitle());
    }

    // Chat Tag:
    // These are injected into the format of global chat messages.

    public String getNameAndTag() {
        return this.getNameAndSomething(this.getTag());
    }

    public String getNameAndTitle(Faction faction) {
        return this.getColorTo(faction) + this.getNameAndTitle();
    }

    public String getNameAndTitle(MemoryFPlayer fplayer) {
        return this.getColorTo(fplayer) + this.getNameAndTitle();
    }

    public String getChatTag() {
        return this.hasFaction() ? String.format(Conf.chatTagFormat, this.getRole().getPrefix() + this.getTag()) : TL.NOFACTION_PREFIX.toString();
    }

    // Colored Chat Tag
    public String getChatTag(Faction faction) {
        return this.hasFaction() ? this.getRelationTo(faction).getColor() + getChatTag() : "";
    }

    // -------------------------------
    // Relation and relation colors
    // -------------------------------

    public String getChatTag(MemoryFPlayer fplayer) {
        return this.hasFaction() ? this.getColorTo(fplayer) + getChatTag() : "";
    }

    public int getKills() {
        return isOnline() ? getPlayer().getStatistic(Statistic.PLAYER_KILLS) : this.kills;
    }

    public int getDeaths() {
        return isOnline() ? getPlayer().getStatistic(Statistic.DEATHS) : this.deaths;

    }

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

    public Relation getRelationToLocation() {
        return Board.getInstance().getFactionAt(new FLocation(this)).getRelationTo(this);
    }

    @Override
    public ChatColor getColorTo(RelationParticipator rp) {
        return RelationUtil.getColorOfThatToMe(this, rp);
    }

    //----------------------------------------------//
    // Health
    //----------------------------------------------//
    public void heal(int amnt) {
        Player player = this.getPlayer();
        if (player == null) {
            return;
        }
        player.setHealth(player.getHealth() + amnt);
    }

    //----------------------------------------------//
    // Power
    //----------------------------------------------//
    public double getPower() {
        this.updatePower();
        return this.power;
    }

    public void alterPower(double delta) {
        this.power += delta;
        if (this.power > this.getPowerMax()) {
            this.power = this.getPowerMax();
        } else if (this.power < this.getPowerMin()) {
            this.power = this.getPowerMin();
        }
    }

    public double getPowerMax() {
        return Conf.powerPlayerMax + this.powerBoost;
    }

    public double getPowerMin() {
        return Conf.powerPlayerMin + this.powerBoost;
    }

    public int getPowerRounded() {
        return (int) Math.round(this.getPower());
    }

    public int getPowerMaxRounded() {
        return (int) Math.round(this.getPowerMax());
    }

    public int getPowerMinRounded() {
        return (int) Math.round(this.getPowerMin());
    }

    public void updatePower() {
        if (this.isOffline()) {
            losePowerFromBeingOffline();
            if (!Conf.powerRegenOffline) {
                return;
            }
        } else if (hasFaction() && getFaction().isPowerFrozen()) {
            return; // Don't let power regen if faction power is frozen.
        }

        long now = GameTime.millis();
        long millisPassed = now - this.lastPowerUpdateTime;
        this.lastPowerUpdateTime = now;

        Player thisPlayer = this.getPlayer();
        if (thisPlayer != null && thisPlayer.isDead()) {
            return;  // don't let dead players regain power until they respawn
        }

        double regeneratedPower = millisPassed * Conf.powerPerMinute / 60000;

        if (Bukkit.getPluginManager().getPlugin("StellarFactions") != null) {
            PowerRegenEvent powerRegenEvent = new PowerRegenEvent(getFaction(), this);
            Runnable applyRegeneration = () -> {
                Bukkit.getServer().getPluginManager().callEvent(powerRegenEvent);

                if (!powerRegenEvent.isCancelled()) alterPower(regeneratedPower);
            };

            if (thisPlayer != null && FactionsPlugin.getInstance().getTaskScheduler()
                    .isOwnedByCurrentThread(thisPlayer)) {
                applyRegeneration.run();
            } else if (thisPlayer != null) {
                FactionsPlugin.getInstance().getTaskScheduler().runForEntity(
                        "power-regeneration-event",
                        thisPlayer,
                        applyRegeneration
                );
            } else {
                FactionsPlugin.getInstance().getTaskScheduler().runGlobal(
                        "power-regeneration-event",
                        applyRegeneration
                );
            }

            return;
        }

        this.alterPower(regeneratedPower);
    }

    public void losePowerFromBeingOffline() {
        if (Conf.powerOfflineLossPerDay > 0.0 && this.power > Conf.powerOfflineLossLimit) {
            long now = GameTime.millis();
            long millisPassed = now - this.lastPowerUpdateTime;
            this.lastPowerUpdateTime = now;

            double loss = millisPassed * Conf.powerOfflineLossPerDay / (24 * 60 * 60 * 1000);
            if (this.power - loss < Conf.powerOfflineLossLimit) {
                loss = this.power;
            }
            this.alterPower(-loss);
        }
    }

    public void onDeath() {
        this.updatePower();
        this.alterPower(-Conf.powerPerDeath);
        if (hasFaction()) {
            getFaction().setLastDeath(GameTime.millis());
        }
    }

    //----------------------------------------------//
    // Territory
    //----------------------------------------------//
    public boolean isInOwnTerritory() {
        return Board.getInstance().getFactionAt(new FLocation(this)) == this.getFaction();
    }

    public boolean isInOthersTerritory() {
        Faction factionHere = Board.getInstance().getFactionAt(new FLocation(this));
        return factionHere != null && factionHere.isNormal() && factionHere != this.getFaction();
    }

    public boolean isInAllyTerritory() {
        return Board.getInstance().getFactionAt(new FLocation(this)).getRelationTo(this).isAlly();
    }

    public boolean isInNeutralTerritory() {
        return Board.getInstance().getFactionAt(new FLocation(this)).getRelationTo(this).isNeutral();
    }

    public boolean isInEnemyTerritory() {
        return Board.getInstance().getFactionAt(new FLocation(this)).getRelationTo(this).isEnemy();
    }

    public void sendFactionHereMessage(Faction from) {
        Faction toShow = Board.getInstance().getFactionAt(getLastStoodAt());

        if (Conf.showFactionTerrtioryChangeMessage) {
            TL.FACTION_LEAVE.send(this, new Refactor("<old>", from.getTag(this)), new Refactor("<new>", toShow.getTag(this)));
        }
    }

    // -------------------------------
    // Actions
    // -------------------------------

    public void leave() {
        Faction myFaction = this.getFaction();

        if (myFaction == null) {
            resetFactionData();
            return;
        }

        boolean perm = myFaction.isPermanent();

        if (!perm && this.getRole() == Role.LEADER && myFaction.getFPlayers().size() > 1) {
            TL.LEAVE_PASSADMIN.send(this);
            return;
        }

        if (!Conf.canLeaveWithNegativePower && this.getPower() < 0) {
            TL.LEAVE_NEGATIVEPOWER.send(this);
            return;
        }

        FPlayerLeaveEvent leaveEvent = new FPlayerLeaveEvent(this, myFaction, FPlayerLeaveEvent.PlayerLeaveReason.LEAVE);
        Bukkit.getServer().getPluginManager().callEvent(leaveEvent);

        if (leaveEvent.isCancelled()) return;


        // Am I the last one in the faction?
        if (myFaction.getFPlayers().size() == 1) {
            EconomyHook.getInstance().transferMoney(this, myFaction, this, EconomyHook.getInstance().getBalance(myFaction.getAccountId()));
        }

        if (myFaction.isNormal()) {
            for (FPlayer fplayer : myFaction.getFPlayersWhereOnline(true)) {
                TL.LEAVE_LEFT.send(fplayer, new Refactor("<player>", this.describeTo(fplayer, true)), new Refactor("<faction>", myFaction.describeTo(this)));
            }
        }

        myFaction.removeAnnouncements(this);

        this.resetFactionData();

        if (myFaction.isNormal() && !perm && myFaction.getFPlayers().isEmpty()) {
            // Remove this faction
/*            for (FPlayer fplayer : FPlayers.getInstance().getOnlinePlayers()) {
                fplayer.msg(TL.LEAVE_DISBANDED, myFaction.describeTo(fplayer, true));
            }*/

            FactionDisbandEvent disbandEvent = new FactionDisbandEvent(getPlayer(), myFaction.getId(), PlayerDisbandReason.LEAVE);
            Bukkit.getPluginManager().callEvent(disbandEvent);

            Factions.getInstance().removeFaction(myFaction.getId());
        }
    }

    public boolean canClaimForFaction(Faction forFaction) {
        return this.isAdminBypassing() || !forFaction.isWilderness() && (forFaction.getId().equals(this.getFaction().getId()) && getFaction().getAccess(this, PermissableAction.CLAIM) == Access.ALLOW) || (forFaction.isSafeZone() && Permission.MANAGE_SAFE_ZONE.has(getPlayer())) || (forFaction.isWarZone() && Permission.MANAGE_WAR_ZONE.has(getPlayer()));
    }

    public boolean canClaimForFactionAtLocation(Faction forFaction, Location location, boolean notifyFailure) {
        return canClaimForFactionAtLocation(forFaction, new FLocation(location), notifyFailure);
    }

    public boolean canClaimForFactionAtLocation(Faction forFaction, FLocation flocation, boolean notifyFailure) {

        Faction myFaction = getFaction();
        Faction currentFaction = Board.getInstance().getFactionAt(flocation);
        int ownedLand = forFaction.getLandRounded();
        int factionBuffer = AtlasConfig.getInstance().getFaction().getBufferZone();
        int worldBuffer = AtlasConfig.getInstance().getFaction().getWorldBorderBuffer() - 1;

        if (Conf.worldGuardChecking && RegionHook.getInstance().isRegionInChunk(flocation) && !this.isAdminBypassing()) {
            // Checks for WorldGuard regions in the chunk attempting to be claimed
            if (notifyFailure) TL.CLAIM_PROTECTED.send(this);
            return false;
        } else if (flocation.isOutsideWorldBorder(AtlasConfig.getInstance().getFaction().getWorldBorderBuffer() - 1)) {
            if (notifyFailure) TL.CLAIM_OUTSIDEWORLDBORDER.send(this);
            return false;
        } else if (Conf.worldsNoClaiming.contains(flocation.getWorldName())) {
            if (notifyFailure) TL.CLAIM_DISABLED.send(this);
            return false;
        } else if (this.isAdminBypassing()) {
            return true;
        } else if (forFaction.isSafeZone() && Permission.MANAGE_SAFE_ZONE.has(getPlayer())) {
            return true;
        } else if (forFaction.isWarZone() && Permission.MANAGE_WAR_ZONE.has(getPlayer())) {
            return true;
        } else if (forFaction.getId().equals(currentFaction.getId())) {
            if (notifyFailure) TL.CLAIM_ALREADYOWN.send(this, new Refactor("%1$s", forFaction.describeTo(this, true)));
            return false;
        } else if (forFaction.getFPlayers().size() < Conf.claimsRequireMinFactionMembers) {
            if (notifyFailure) TL.CLAIM_MEMBERS.send(this, new Refactor("%1$s", Conf.claimsRequireMinFactionMembers));
            return false;
        } else if (currentFaction.isSafeZone()) {
            if (notifyFailure) TL.CLAIM_SAFEZONE.send(this);
            return false;
        } else if (currentFaction.isWarZone()) {
            if (notifyFailure) TL.CLAIM_WARZONE.send(this);
            return false;
        } else if (AtlasConfig.getInstance().getFaction().isOverclaimAllowed() && ownedLand >= forFaction.getPowerRounded()) {
            if (notifyFailure) TL.CLAIM_POWER.send(this);
            return false;
        } else if (Conf.claimedLandsMax != 0 && ownedLand >= Conf.claimedLandsMax && forFaction.isNormal()) {
            if (notifyFailure) TL.CLAIM_LIMIT.send(this);
            return false;
        } else if (currentFaction.isNormal() && currentFaction.getRelationTo(forFaction).isAtLeast(Relation.TRUCE)) {
            if (notifyFailure) TL.CLAIM_ALLY.send(this);
            return false;
        } else if (Conf.claimsMustBeConnected && !this.isAdminBypassing() && myFaction.getLandRoundedInWorld(flocation.getWorldName()) > 0 && !Board.getInstance().isConnectedLocation(flocation, myFaction) && (!Conf.claimsCanBeUnconnectedIfOwnedByOtherFaction || !currentFaction.isNormal())) {
            if (Conf.claimsCanBeUnconnectedIfOwnedByOtherFaction) {
                if (notifyFailure) TL.CLAIM_CONTIGIOUS.send(this);
            } else {
                if (notifyFailure) TL.CLAIM_FACTIONCONTIGUOUS.send(this);
            }
            return false;
        } else if (factionBuffer > 0 && Board.getInstance().hasFactionWithin(flocation, myFaction, factionBuffer)) {
            if (notifyFailure) TL.CLAIM_TOOCLOSETOOTHERFACTION.send(this, new Refactor("<size>", factionBuffer));
            return false;
        } else if (flocation.isOutsideWorldBorder(worldBuffer)) {
            if (worldBuffer > 0) {
                if (notifyFailure) TL.CLAIM_OUTSIDEBORDERBUFFER.send(this, new Refactor("<size>", worldBuffer));
            } else {
                if (notifyFailure) TL.CLAIM_OUTSIDEWORLDBORDER.send(this);
            }
            return false;
        } else if (currentFaction.isNormal()) {
            if (!currentFaction.hasLandInflation()) {
                if (notifyFailure) TL.CLAIM_THISISSPARTA.send(this, new Refactor("%1$s", currentFaction.getTag(this)));
                return false;
            }
            if (!AtlasConfig.getInstance().getFaction().isOverclaimAllowed()) {
                if (notifyFailure) TL.CLAIM_OVERCLAIM_DISABLED.send(this);
                return false;
            }
            if (!Board.getInstance().isBorderLocation(flocation)) {
                if (notifyFailure) TL.CLAIM_BORDER.send(this);
                return false;
            }
        }

        return true;
    }

    public boolean attemptClaim(Faction forFaction, Location location, boolean notifyFailure) {
        return attemptClaim(forFaction, new FLocation(location), notifyFailure);
    }

    public boolean attemptClaim(Faction forFaction, FLocation flocation, boolean notifyFailure) {
        return attemptClaim(forFaction, flocation, notifyFailure, true);
    }

    public boolean shouldBeSaved() {
        return this.hasFaction() || (this.getPowerRounded() != this.getPowerMaxRounded() && this.getPowerRounded() != (int) Math.round(Conf.powerPlayerStarting));
    }

    public Player getPlayer() {
        return Bukkit.getPlayer(UUID.fromString(this.getId()));
    }

    public boolean isOnline() {
        return this.getPlayer() != null;
    }

    // make sure target player should be able to detect that this player is online
    public boolean isOnlineAndVisibleTo(Player player) {
        Player target = this.getPlayer();
        return target != null && player.canSee(target);
    }

    public boolean isOffline() {
        return !isOnline();
    }

    public boolean isFlying() {
        return isFlying;
    }

    public void setFlying(boolean fly) {
        setFFlying(fly, false);
    }

    public void setFFlying(boolean fly, boolean damage) {
        Player player = getPlayer();

        if (player != null) {
            player.setAllowFlight(fly);
            player.setFlying(fly);
        }

        if (!damage) {
            TL.COMMAND_FLY_CHANGE.send(getPlayer(), new Refactor("<status>", fly ? "&aenabled" : "&cdisabled"));
            if (!fly) {
                TL.COMMAND_FLY_COOLDOWN.send(this, new Refactor("<amount>", AtlasConfig.getInstance().getFly().getDamageCooldownSeconds()));
            }

        } else {
            TL.COMMAND_FLY_DAMAGE.send(this);
        }

        // If leaving fly mode, don't let them take fall damage for x seconds.
        if (!fly) {
            int cooldown = AtlasConfig.getInstance().getFly().getFallDamageCooldownSeconds();

            // If the value is 0 or lower, make them take fall damage.
            // Otherwise, start a timer and have this cancel after a few seconds.
            // Short task so we're just doing it in method. Not clean but eh.
            if (cooldown > 0) {
                setTakeFallDamage(false);

                if (player != null) {
                    FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                            "fly-fall-damage-cooldown",
                            player,
                            20L * cooldown,
                            () -> setTakeFallDamage(true)
                    );
                } else {
                    setTakeFallDamage(true);
                }
            }
        }

        isFlying = fly;
    }

    public boolean shouldTakeFallDamage() {
        return this.shouldTakeFallDamage;
    }

    public void setTakeFallDamage(boolean fallDamage) {
        this.shouldTakeFallDamage = fallDamage;
    }

    // The two legacy JSON fields describe the prompt. Only a live session owns its timeout and reply.
    public boolean isEnteringPassword() {
        return warpPrompt != null;
    }

    public synchronized void setEnteringPassword(boolean toggle, String warp) {
        if (toggle) {
            beginWarpPrompt(warp, null);
            return;
        }
        enteringPasswordWarp = "";
        enteringPassword = false;
        warpPrompt = null;
    }

    public synchronized WarpPrompt beginWarpPrompt(String name, FactionWarp destination) {
        enteringPasswordWarp = name;
        enteringPassword = true;
        warpPrompt = new WarpPrompt(name, destination);
        return warpPrompt;
    }

    public synchronized boolean finishWarpPrompt(WarpPrompt expected) {
        if (expected == null || warpPrompt != expected) return false;
        setEnteringPassword(false, "");
        return true;
    }

    public static final class WarpPrompt {
        @Getter
        private final String name;
        private final FactionWarp destination;
        private boolean claimed;

        private WarpPrompt(String name, FactionWarp destination) {
            this.name = name;
            this.destination = destination;
        }

        public boolean matches(FactionWarp current) {
            // The legacy name-only API has no destination until the player replies.
            return current != null && (destination == null || destination == current);
        }

        // A reply received before the deadline owns this attempt even if its entity task runs later.
        public synchronized boolean claim() {
            if (claimed) return false;
            claimed = true;
            return true;
        }
    }

    // -------------------------------------------- //
    // Message Sending Helpers
    // -------------------------------------------- //

    public synchronized String getEnteringWarp() {
        return enteringPasswordWarp;
    }

    @Override
    public void sendMessage(AtlasMessage message) {
        Player player = getPlayer();
        if (player != null) message.send(player);
    }

    @Override
    public void sendMessage(List<AtlasMessage> messages) {
        Player player = getPlayer();
        if (player == null) {
            return;
        }

        for (AtlasMessage msg : messages) {
            msg.send(player);
        }
    }

    public int getMapHeight() {
        if (this.mapHeight < 1) {
            this.mapHeight = Conf.mapHeight;
        }

        return this.mapHeight;
    }

    public void setMapHeight(int height) {
        this.mapHeight = Math.min(height, (Conf.mapHeight * 2));
    }

    public String getNameAndTitle(FPlayer fplayer) {
        return this.getColorTo(fplayer) + this.getNameAndTitle();
    }

    @Override
    public String getChatTag(FPlayer fplayer) {
        return this.hasFaction() ? this.getRelationTo(fplayer).getColor() + getChatTag() : "";
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public void setId(String id) {
        this.id = id;
    }

    public abstract void remove();

    @Override
    public void clearWarmup() {
        if (warmup != null) {
            WarmupScheduler.cancel(warmupTask);
            this.stopWarmup();
        }
    }

    @Override
    public void stopWarmup() {
        warmup = null;
    }

    @Override
    public boolean isWarmingUp() {
        return warmup != null;
    }

    @Override
    public WarmUpUtil.Warmup getWarmupType() {
        return warmup;
    }

    @Override
    public void addWarmup(WarmUpUtil.Warmup warmup, int taskId) {
        if (this.warmup != null) {
            this.clearWarmup();
        }
        this.warmup = warmup;
        this.warmupTask = taskId;
    }

    @Override
    public boolean checkIfNearbyEnemies() {

        Player me = this.getPlayer();

        if (me == null || me.hasPermission("factions.fly.bypassnearbyenemycheck")) return false;

        int radius = Conf.stealthFlyCheckRadius;

        for (Entity entity : me.getNearbyEntities(radius, 255, radius)) {

            if (entity == null) continue;

            if (!(entity instanceof Player)) continue;

            Player target = (((Player) entity).getPlayer());

            if (target == null) continue;

            FPlayer factionTarget = FPlayers.getInstance().getByPlayer(target);

            if (factionTarget == null || factionTarget.isVanished()) continue;

            if (this.getRelationTo(factionTarget) == Relation.ENEMY && !factionTarget.isStealthEnabled()) {
                FlyControl.disableFly(this);
                Bukkit.getServer().getPluginManager().callEvent(new FPlayerStoppedFlying(this));
                return true;
            }
        }

        return false;
    }

    @Override
    public Boolean canflyinWilderness() {
        return getPlayer().hasPermission("factions.fly.wilderness");
    }

    @Override
    public Boolean canflyinWarzone() {
        return getPlayer().hasPermission("factions.fly.warzone");

    }

    @Override
    public Boolean canflyinSafezone() {
        return getPlayer().hasPermission("factions.fly.safezone");

    }

    @Override
    public Boolean canflyinEnemy() {
        return getPlayer().hasPermission("factions.fly.enemy");

    }

    @Override
    public Boolean canflyinAlly() {
        return getPlayer().hasPermission("factions.fly.ally");

    }

    @Override
    public Boolean canflyinTruce() {
        return getPlayer().hasPermission("factions.fly.truce");

    }

    @Override
    public Boolean canflyinNeutral() {
        return getPlayer().hasPermission("factions.fly.neutral");

    }

    @Override
    public boolean isInspectMode() {
        return inspectMode;
    }

    @Override
    public void setInspectMode(boolean status) {
        inspectMode = status;
    }

    public boolean attemptClaim(Faction forFaction, FLocation flocation, boolean notifyFailure, boolean msg) {
        return new ClaimAttempt(this, forFaction, flocation).claim(notifyFailure, msg);
    }


    @Override
    public String getRolePrefix() {

        switch (getRole()) {
            case RECRUIT:
                return Conf.prefixRecruit;
            case NORMAL:
                return Conf.prefixNormal;
            case MODERATOR:
                return Conf.prefixMod;
            case COLEADER:
                return Conf.prefixCoLeader;
            case LEADER:
                return Conf.prefixLeader;
        }

        return null;
    }

    @Override
    public boolean hasMoney(int amt) {
        if (EconomyHook.getInstance().getBalance(getPlayer()) >= amt) {
            return true;
        } else {
            getPlayer().closeInventory();
            TL.GENERIC_NOTENOUGHMONEY.send(this);
            return false;
        }
    }

    @Override
    public void takeMoney(int amt) {
        if (hasMoney(amt) && EconomyHook.getInstance().withdraw(getPlayer(), amt)) {
            TL.GENERIC_MONEYTAKE.send(this, new Refactor("<amount>", amt));
        }
    }
}
