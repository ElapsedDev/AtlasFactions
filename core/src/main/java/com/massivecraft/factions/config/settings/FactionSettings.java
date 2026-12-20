package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.config.adapter.FactionAdapter;
import com.massivecraft.factions.relation.Relation;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Getter
public final class FactionSettings {

    @ConfigValue(value = "progression", file = "factions.yml",
            adapter = ProgressionSettings.Adapter.class, writeDefault = false)
    private ProgressionSettings progression;

    @ConfigValue(value = "faction-settings.anti-tracker-bot", file = "factions.yml")
    private boolean antiTracker = true;

    @ConfigValue(value = "faction-settings.anti-tracker-placeholders", file = "factions.yml")
    private List<String> antiTrackerPlaceholders = Collections.singletonList("{chunks}");

    @ConfigValue(value = "faction-settings.max-relations.enabled", file = "factions.yml")
    private boolean maxRelationsEnabled = true;

    @ConfigValue(value = "faction-settings.max-relations.ally", file = "factions.yml")
    private int maxAllies = 0;

    @ConfigValue(value = "faction-settings.max-relations.truce", file = "factions.yml")
    private int maxTruces = 0;

    @ConfigValue(value = "faction-settings.max-relations.neutral", file = "factions.yml")
    private int maxNeutrals = -1;

    @ConfigValue(value = "faction-settings.max-relations.enemy", file = "factions.yml")
    private int maxEnemies = -1;

    @ConfigValue(value = "faction-settings.warmups.f-warp", file = "factions.yml")
    private long factionWarpWarmup = 5L;

    @ConfigValue(value = "faction-settings.warmups.f-home", file = "factions.yml")
    private long factionHomeWarmup = 5L;

    @ConfigValue(value = "faction-settings.world-border-buffer", file = "factions.yml")
    private int worldBorderBuffer = 1;

    @ConfigValue(value = "faction-settings.allow-overclaim", file = "factions.yml")
    private boolean overclaimAllowed = true;

    @ConfigValue(value = "faction-settings.powerfreeze", file = "factions.yml")
    private int powerFreezeSeconds = 0;

    @ConfigValue(value = "faction-settings.buffer-zone", file = "factions.yml")
    private int bufferZone = 0;

    @ConfigValue(value = "faction-settings.dtr", file = "factions.yml")
    private boolean dtr = false;

    @ConfigValue(value = "faction-settings.raidable", file = "factions.yml")
    private boolean raidable = false;

    @ConfigValue(value = "faction-settings.stuck.delay", file = "factions.yml")
    private long stuckDelay = 30L;

    @ConfigValue(value = "faction-settings.stuck.radius", file = "factions.yml")
    private int stuckRadius = 10;

    @ConfigValue(value = "faction-settings.base-region-radius", file = "factions.yml")
    private int baseRegionRadius = 32;

    @ConfigValue(value = "faction-settings.default-relation", file = "factions.yml")
    private String defaultRelation = "enemy";

    @ConfigValue(value = "faction-settings.minimal-show", file = "factions.yml")
    private boolean minimalShow = false;

    @ConfigValue(value = "faction-settings.broadcast.open", file = "factions.yml")
    private boolean broadcastOpen = false;

    @ConfigValue(value = "faction-settings.broadcast.disband", file = "factions.yml")
    private boolean broadcastDisband = false;

    @ConfigValue(value = "faction-settings.broadcast.creation", file = "factions.yml")
    private boolean broadcastCreation = true;

    @ConfigValue(value = "faction-settings.show-exempt", file = "factions.yml")
    private List<String> showExempt = Collections.singletonList("Wilderness");

    @ConfigValue(value = "faction-settings.default-rules", file = "factions.yml")
    private List<String> defaultRules = Collections.emptyList();

    @ConfigValue(value = "faction-settings.near-radius", file = "factions.yml")
    private int nearRadius = 50;

    @ConfigValue(value = "chest-settings.title", file = "factions.yml")
    private String chestTitle = "&6&l<faction>'s &fFaction Chest";

    @Getter(AccessLevel.NONE)
    @ConfigValue(value = "chest-settings.blacklisted-items", file = "factions.yml",
            adapter = ChestBlacklist.Adapter.class, writeDefault = false)
    private ChestBlacklist chestBlacklist = new ChestBlacklist();

    public boolean hasChestBlacklist() {
        return !chestBlacklist.isEmpty();
    }

    public boolean isChestItemBlacklisted(ItemStack item) {
        return chestBlacklist.matches(item);
    }

    @ConfigValue(value = "faction-settings.title-bar.enabled", file = "factions.yml")
    private boolean titleBarEnabled = true;

    @ConfigValue(value = "faction-settings.title-bar.faction-land-change.title", file = "factions.yml")
    private String factionLandTitle = "<faction>";

    @ConfigValue(value = "faction-settings.title-bar.faction-land-change.subtitle", file = "factions.yml")
    private String factionLandSubtitle = "<description>";

    @ConfigValue("findfactionsexploit.log")
    private boolean exploitLogging = false;

    @ConfigValue(value = "commands.chest", file = "factions.yml")
    private boolean chestCommand = true;

    @ConfigValue(value = "commands.missions", file = "factions.yml")
    private boolean missionsCommand = true;

    @ConfigValue(value = "commands.strikes", file = "factions.yml")
    private boolean strikesCommand = true;

    @ConfigValue(value = "commands.base-region", file = "factions.yml")
    private boolean baseRegionCommand = true;

    @ConfigValue(value = "commands.corners", file = "factions.yml")
    private boolean cornersCommand = true;

    @ConfigValue(value = "commands.wild", file = "factions.yml")
    private boolean wildCommand = true;

    @ConfigValue(value = "commands.wand", file = "factions.yml")
    private boolean wandCommand = true;

    @ConfigValue(value = "commands.reserve", file = "factions.yml")
    private boolean reserveCommand = true;

    @ConfigValue(value = "commands.announcements", file = "factions.yml")
    private boolean announcementsCommand = true;

    @ConfigValue(value = "commands.inventory-see", file = "factions.yml")
    private boolean inventorySeeCommand = true;

    @ConfigValue(value = "commands.low-power", file = "factions.yml")
    private boolean lowPowerCommand = true;

    @ConfigValue(value = "commands.spawner-monitor", file = "factions.yml")
    private boolean spawnerMonitorCommand = true;

    @ConfigValue(value = "commands.tnt-vault", file = "factions.yml")
    private boolean tntVaultCommand = true;

    @ConfigValue(value = "commands.alt", file = "factions.yml")
    private boolean altCommand = true;

    @ConfigValue(value = "commands.money-vault", file = "factions.yml")
    private boolean moneyVaultCommand = true;

    @ConfigValue(value = "commands.exp-vault", file = "factions.yml")
    private boolean expVaultCommand = true;

    @ConfigValue(value = "commands.focus", file = "factions.yml")
    private boolean focusCommand = true;

    @ConfigValue(value = "commands.inspect-mode", file = "factions.yml")
    private boolean inspectCommand = true;

    @ConfigValue(value = "commands.login-monitor", file = "factions.yml")
    private boolean loginMonitorCommand = true;

    @ConfigValue(value = "commands.logs", file = "factions.yml")
    private boolean logsCommand = true;

    @ConfigValue(value = "commands.near", file = "factions.yml")
    private boolean nearCommand = true;

    @ConfigValue(value = "commands.faction-homes", file = "factions.yml")
    private boolean factionHomesCommand = true;

    @ConfigValue(value = "commands.self-coords", file = "factions.yml")
    private boolean selfCoordsCommand = true;

    @ConfigValue(value = "commands.drain", file = "factions.yml")
    private boolean drainCommand = true;

    @ConfigValue(value = "commands.fly", file = "factions.yml")
    private boolean flyCommand = true;

    @ConfigValue(value = "commands.player-settings", file = "factions.yml")
    private boolean playerSettingsCommand = true;

    @ConfigValue(value = "commands.faction-shields", file = "factions.yml")
    private boolean factionShieldsCommand = true;

    @ConfigValue(value = "commands.faction-shop", file = "factions.yml")
    private boolean factionShopCommand = true;

    @ConfigValue(value = "commands.stuck", file = "factions.yml")
    private boolean stuckCommand = true;

    @ConfigValue(value = "commands.rules", file = "factions.yml")
    private boolean rulesCommand = true;

    @ConfigValue(value = "commands.paypal", file = "factions.yml")
    private boolean paypalCommand = true;

    @ConfigValue(value = "commands.discord", file = "factions.yml")
    private boolean discordCommand = true;

    @ConfigValue(value = "commands.vault", file = "factions.yml")
    private boolean vaultCommand = true;

    @ConfigValue(value = "commands.upgrades", file = "factions.yml")
    private boolean upgradesCommand = true;

    @ConfigValue(value = "commands.points", file = "factions.yml")
    private boolean pointsCommand = true;

    @ConfigValue(value = "commands.tnt", file = "factions.yml")
    private boolean tntCommand = true;

    @ConfigValue(value = "commands.tnt-fill", file = "factions.yml")
    private boolean tntFillCommand = true;

    @ConfigValue(value = "commands.warp", file = "factions.yml")
    private boolean warpCommand = true;

    @ConfigValue(value = "commands.roster", file = "factions.yml")
    private boolean rosterCommand = true;

    @ConfigValue(value = "commands.raidclaims", file = "factions.yml")
    private boolean raidClaimsCommand = true;

    @ConfigValue(value = "help-settings.auto", file = "factions.yml")
    private boolean automaticHelp = false;

    @ConfigValue(value = "help-settings.entries", file = "factions.yml")
    private int helpEntries = 9;

    @ConfigValue(value = "help-settings.header", file = "factions.yml")
    private List<String> helpHeader = Collections.emptyList();

    @ConfigValue(value = "help-settings.footer", file = "factions.yml")
    private List<String> helpFooter = Collections.emptyList();

    @ConfigValue(
            value = "help-settings.custom",
            file = "factions.yml",
            adapter = FactionAdapter.StringListMap.class,
            writeDefault = false
    )
    private Map<String, List<String>> helpPages = Collections.emptyMap();

    @ConfigValue(value = "show", file = "factions.yml")
    private List<String> show = Collections.emptyList();

    @ConfigValue(value = "list.header", file = "factions.yml")
    private String listHeader = "&e&m----------&r&e[ &2Faction List &9{pagenumber}&e/&9{pagecount} &e]&m----------";

    @ConfigValue(value = "list.factionless", file = "factions.yml")
    private String listFactionless = "<i>Factionless<i> {factionless} online";

    @ConfigValue(value = "list.entry", file = "factions.yml")
    private String listEntry = "<a>{faction} <i>{online} / {members} online";

    @ConfigValue(value = "faction-raid-status", file = "factions.yml")
    private List<String> factionRaidStatus = Collections.emptyList();

    @ConfigValue(value = "baseregion-notification.enabled", file = "factions.yml")
    private boolean baseRegionNotification = true;

    @ConfigValue(value = "baseregion-notification.message", file = "factions.yml")
    private List<String> baseRegionNotificationMessage = Collections.emptyList();

    @ConfigValue(value = "tooltips.list", file = "factions.yml")
    private List<String> factionTooltip = Collections.emptyList();

    @ConfigValue(value = "tooltips.show", file = "factions.yml")
    private List<String> playerTooltip = Collections.emptyList();

    @ConfigValue(value = "faction-settings.disable-pistons-in-territory", file = "factions.yml")
    private boolean pistonDisabledInTerritory = false;

    @ConfigValue(value = "faction-settings.hcf-enabled", file = "factions.yml")
    private boolean hcfEnabled = false;

    @ConfigValue(value = "anti-sethome.enabled", file = "factions.yml")
    private boolean antiEnemySetHome = true;

    @ConfigValue(value = "faction-settings.toggles.grace", file = "factions.yml")
    private boolean grace = false;

    @ConfigValue(value = "faction-settings.toggles.sotw", file = "factions.yml")
    private boolean sotw = false;

    @ConfigValue(value = "faction-settings.toggles.spawner_lock", file = "factions.yml")
    private boolean spawnerLock = false;

    @ConfigValue(value = "faction-settings.toggles.shields_lock", file = "factions.yml")
    private boolean shieldLock = false;

    @ConfigValue(value = "faction-settings.prevent-self-explosion-in-land", file = "factions.yml")
    private boolean territoryExplosionSafeCheck = true;

    @ConfigValue(value = "faction-settings.faction-map-cooldown", file = "factions.yml")
    private long mapCooldown = 2_000L;

    @ConfigValue(value = "commands.see-chunk", file = "factions.yml")
    private boolean seeChunkEnabled = true;

    @ConfigValue(value = "faction-settings.see-chunk.interval", file = "factions.yml")
    private long seeChunkIntervalTicks = 5L;

    @ConfigValue(value = "anti-sethome.expiration", file = "factions.yml")
    private long temporaryHomeExpiration = 90_000L;

    @ConfigValue(
            value = "warp-settings.icon-menu.icons",
            file = "menus.yml",
            adapter = FactionAdapter.WarpIcons.class,
            writeDefault = false
    )
    private Set<ItemStack> warpIcons = Collections.emptySet();

    @ConfigValue(
            value = "perm-settings.permission-items",
            file = "menus.yml",
            adapter = FactionAdapter.PermissionPage.class,
            writeDefault = false
    )
    private int maxPermissionPage = 0;

    @ConfigValue(
            value = "mission-settings.valid-entities",
            file = "menus.yml",
            adapter = FactionAdapter.ValidEntityTypes.class,
            writeDefault = false
    )
    private Set<EntityType> validEntityTypes = Collections.emptySet();

    public Set<ItemStack> getWarpIcons() {
        Set<ItemStack> icons = new LinkedHashSet<>();
        for (ItemStack icon : warpIcons) icons.add(icon.clone());
        return Collections.unmodifiableSet(icons);
    }

    public int getMaxRelations(Relation relation) {
        switch (relation) {
            case ALLY:
                return maxAllies;
            case TRUCE:
                return maxTruces;
            case NEUTRAL:
                return maxNeutrals;
            case ENEMY:
                return maxEnemies;
            default:
                return -1;
        }
    }
}
