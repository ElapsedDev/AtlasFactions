package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.adapter.MenuAdapter;
import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.records.FactionAction;
import lombok.Getter;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Getter
public final class MenuSettings {

    @ConfigValue(value = "shield-settings.enabled", file = "menus.yml")
    private boolean shieldsEnabled = true;

    @ConfigValue(value = "dashboard.duties.title", file = "menus.yml")
    private String dutyTitle = "&8<board> | <view>";

    @ConfigValue(value = "dashboard.duties.rows", file = "menus.yml")
    private int dutyRows = 4;

    @ConfigValue(value = "dashboard.duties.labels", file = "menus.yml",
            adapter = MenuAdapter.Labels.class, writeDefault = false)
    private Map<String, String> dutyLabels = Collections.emptyMap();

    @ConfigValue(value = "dashboard.duties.buttons", file = "menus.yml",
            adapter = MenuAdapter.DashboardItems.class, writeDefault = false)
    private List<MenuEntry.Item> dutyButtons = Collections.emptyList();

    @ConfigValue(value = "dashboard.recruitment.title", file = "menus.yml")
    private String recruitmentTitle = "&8Recruitment | <view>";

    @ConfigValue(value = "dashboard.recruitment.rows", file = "menus.yml")
    private int recruitmentRows = 4;

    @ConfigValue(value = "dashboard.recruitment.labels", file = "menus.yml",
            adapter = MenuAdapter.Labels.class, writeDefault = false)
    private Map<String, String> recruitmentLabels = Collections.emptyMap();

    @ConfigValue(value = "dashboard.recruitment.buttons", file = "menus.yml",
            adapter = MenuAdapter.DashboardItems.class, writeDefault = false)
    private List<MenuEntry.Item> recruitmentButtons = Collections.emptyList();

    @ConfigValue(value = "dashboard.title", file = "menus.yml")
    private String dashboardTitle = "&8Faction menu";

    @ConfigValue(value = "dashboard.rows", file = "menus.yml")
    private int dashboardRows = 4;

    @ConfigValue(value = "dashboard.shortcuts", file = "menus.yml",
            adapter = MenuAdapter.DashboardItems.class, writeDefault = false)
    private List<MenuEntry.Item> dashboardShortcuts = Collections.emptyList();

    @ConfigValue(value = "dashboard.checks.title", file = "menus.yml")
    private String checksTitle = "&8Defense checks";

    @ConfigValue(value = "dashboard.checks.rows", file = "menus.yml")
    private int checksRows = 3;

    @ConfigValue(value = "dashboard.checks.buttons", file = "menus.yml",
            adapter = MenuAdapter.DashboardItems.class, writeDefault = false)
    private List<MenuEntry.Item> checksButtons = Collections.emptyList();

    @ConfigValue(value = "dashboard.defense.title", file = "menus.yml")
    private String defenseTitle = "&8Faction defense";

    @ConfigValue(value = "dashboard.defense.rows", file = "menus.yml")
    private int defenseRows = 4;

    @ConfigValue(value = "dashboard.defense.buttons", file = "menus.yml",
            adapter = MenuAdapter.DashboardItems.class, writeDefault = false)
    private List<MenuEntry.Item> defenseButtons = Collections.emptyList();

    @ConfigValue(value = "dashboard.alert-settings.title", file = "menus.yml")
    private String alertSettingsTitle = "&8Notifications and navigation";

    @ConfigValue(value = "dashboard.alert-settings.rows", file = "menus.yml")
    private int alertSettingsRows = 3;

    @ConfigValue(value = "dashboard.alert-settings.buttons", file = "menus.yml",
            adapter = MenuAdapter.DashboardItems.class, writeDefault = false)
    private List<MenuEntry.Item> alertSettingsButtons = Collections.emptyList();

    @ConfigValue(value = "dashboard.stats.alerts-title", file = "menus.yml")
    private String alertsTitle = "&8Faction alerts";

    @ConfigValue(value = "dashboard.stats.history-title", file = "menus.yml")
    private String checkHistoryTitle = "&8Check history";

    @ConfigValue(value = "dashboard.stats.rankings-title", file = "menus.yml")
    private String checkRankingsTitle = "&8Check rankings";

    public String checkLabel(CheckType type) {
        return statsLabels.getOrDefault(type.getCommand(), type.getCommand());
    }

    @ConfigValue(value = "dashboard.stats.levels-title", file = "menus.yml")
    private String levelsTitle = "&8Faction levels";

    @ConfigValue(value = "dashboard.stats.quests-title", file = "menus.yml")
    private String questsTitle = "&8Faction quests";

    @ConfigValue(value = "dashboard.stats.achievements-title", file = "menus.yml")
    private String achievementsTitle = "&8Faction achievements";

    @ConfigValue(value = "dashboard.stats.perks-title", file = "menus.yml")
    private String perksTitle = "&8Faction perks";

    @ConfigValue(value = "dashboard.stats.activity-title", file = "menus.yml")
    private String activityTitle = "&8Member activity";

    @ConfigValue(value = "dashboard.stats.contributions-title", file = "menus.yml")
    private String contributionsTitle = "&8Contributions";

    @ConfigValue(value = "dashboard.stats.raids-title", file = "menus.yml")
    private String raidsTitle = "&8Raid reports";

    @ConfigValue(value = "dashboard.stats.top-title", file = "menus.yml")
    private String topTitle = "&8Faction Top";

    @ConfigValue(value = "dashboard.stats.rows", file = "menus.yml")
    private int statsRows = 6;

    @ConfigValue(value = "dashboard.stats.player-heads", file = "menus.yml")
    private boolean statsPlayerHeads = true;

    @ConfigValue(value = "dashboard.stats.buttons", file = "menus.yml",
            adapter = MenuAdapter.DashboardItems.class, writeDefault = false)
    private List<MenuEntry.Item> statsButtons = Collections.emptyList();

    @ConfigValue(value = "dashboard.stats.labels", file = "menus.yml",
            adapter = MenuAdapter.Labels.class, writeDefault = false)
    private Map<String, String> statsLabels = Collections.emptyMap();

    @ConfigValue(value = "buttons.confirm-title", file = "menus.yml")
    private String confirmTitle = "&6Confirm Menu";

    @ConfigValue(value = "alt-settings.alt-menu.title", file = "menus.yml")
    private String altTitle = "&6Alt Settings";

    @ConfigValue(value = "log-settings.title", file = "menus.yml")
    private String auditLogTitle = "&6Audit Log";

    @ConfigValue(value = "log-settings.panel-title", file = "menus.yml")
    private String auditLogPanelTitle = "&6<log-type> &6Audit Log";

    @ConfigValue(value = "corner-settings.title", file = "menus.yml")
    private String cornerTitle = "&eFaction Corners";

    @ConfigValue(value = "corner-settings.rows", file = "menus.yml")
    private int cornerRows = 1;

    @ConfigValue(value = "corner-settings.permission", file = "menus.yml")
    private String cornerPermission = "factions.corners.view";

    @ConfigValue(value = "corner-settings.back-button.slot", file = "menus.yml")
    private int cornerBackSlot = 8;

    @ConfigValue(value = "corner-settings.panel", file = "menus.yml",
            adapter = MenuAdapter.CornerPanels.class, writeDefault = false)
    private List<MenuEntry.CornerPanel> cornerPanels = Collections.emptyList();

    @ConfigValue(value = "player-settings.title", file = "menus.yml")
    private String playerSettingsTitle = "&6Personal Settings";

    @ConfigValue(value = "player-settings.rows", file = "menus.yml")
    private int playerSettingsRows = 3;

    @ConfigValue(value = "player-settings.settings", file = "menus.yml",
            adapter = MenuAdapter.PlayerSettings.class, writeDefault = false)
    private List<MenuEntry.Item> playerSettings = Collections.emptyList();

    @ConfigValue(value = "shop-settings.title", file = "menus.yml")
    private String shopTitle = "&6Faction Shop";

    @ConfigValue(value = "shop-settings.rows", file = "menus.yml")
    private int shopRows = 3;

    @ConfigValue(value = "shop-settings.items", file = "menus.yml",
            adapter = MenuAdapter.ShopItems.class, writeDefault = false)
    private List<MenuEntry.Shop> shopItems = Collections.emptyList();

    @ConfigValue(value = "warp-settings.icon-menu.title", file = "menus.yml")
    private String warpIconTitle = "&6Warp Icons";

    @ConfigValue(value = "warp-settings.warp-menu.title", file = "menus.yml")
    private String warpTitle = "&6Faction Warps";

    @ConfigValue(value = "warp-settings.warp-menu.rows", file = "menus.yml")
    private int warpRows = 3;

    @ConfigValue(
            value = "warp-settings.warp-menu.slots",
            file = "menus.yml",
            adapter = MenuAdapter.IntegerList.class,
            writeDefault = false
    )
    private List<Integer> warpSlots = Collections.emptyList();

    @ConfigValue(value = "warp-settings.password-timeout", file = "menus.yml")
    private long warpPasswordTimeoutSeconds = 5L;

    @ConfigValue(value = "warp-settings.warm-up", file = "menus.yml")
    private int warpWarmup = 0;

    @ConfigValue(value = "warp-settings.max-warps", file = "menus.yml")
    private int maxWarps = 5;

    @ConfigValue(value = "warp-settings.cost.enabled", file = "menus.yml")
    private boolean warpCostEnabled = false;

    @ConfigValue(value = "warp-settings.cost.activate", file = "menus.yml")
    private double warpActivationCost = 100.0D;

    @ConfigValue(value = "inventorysee-settings.title", file = "menus.yml")
    private String inventorySeeTitle = "&6<player>'s Inventory";

    @ConfigValue(value = "mission-settings.title", file = "menus.yml")
    private String missionTitle = "&6Faction Mission Settings";

    @ConfigValue(value = "mission-settings.rows", file = "menus.yml")
    private int missionRows = 1;

    @ConfigValue(value = "mission-settings.style", file = "menus.yml")
    private String missionStyle = "RANDOM";

    @ConfigValue(value = "mission-settings.disable-button.slot", file = "menus.yml")
    private int missionDisableSlot = 8;

    @ConfigValue(value = "mission-settings.random.slot", file = "menus.yml")
    private int missionRandomSlot = 4;

    @ConfigValue(value = "mission-settings.missions", file = "menus.yml",
            adapter = MenuAdapter.Missions.class, writeDefault = false)
    private List<MenuEntry.Mission> missions = Collections.emptyList();

    @ConfigValue(value = "perm-settings.title", file = "menus.yml")
    private String permissionTitle = "&6Faction Permissions";

    @ConfigValue(value = "perm-settings.permission-items", file = "menus.yml",
            adapter = MenuAdapter.PermissionItems.class, writeDefault = false)
    private Map<PermissableAction, Integer> permissionSlots = Collections.emptyMap();

    @ConfigValue(value = "log-settings", file = "menus.yml",
            adapter = MenuAdapter.AuditSlots.class, writeDefault = false)
    private Map<FactionAction, Integer> auditLogSlots = Collections.emptyMap();

    @ConfigValue(value = "raidclaims-settings.menu.title", file = "menus.yml")
    private String raidClaimTitle = "&cRaid Claims";

    @ConfigValue(value = "raidclaims-settings.menu.rows", file = "menus.yml")
    private int raidClaimRows = 1;

    @ConfigValue(value = "raidclaims-settings.cost", file = "menus.yml")
    private int raidClaimCost = 1_000_000;

    @ConfigValue(value = "raidclaims-settings.timer", file = "menus.yml")
    private long raidClaimDurationSeconds = 3_600L;

    @ConfigValue(value = "raidclaims-settings.radius", file = "menus.yml")
    private int raidClaimRadius = 9;

    @ConfigValue(value = "raidclaims-settings.information-item.slot", file = "menus.yml")
    private int raidClaimInformationSlot = 0;

    @ConfigValue(value = "raidclaims-settings.claim-item.slot", file = "menus.yml")
    private int raidClaimPurchaseSlot = 4;

    @ConfigValue(value = "raidclaims-settings.list-item.slot", file = "menus.yml")
    private int raidClaimListSlot = 8;

    @ConfigValue(value = "roster-settings.rotation-cooldown", file = "menus.yml")
    private long rosterRotationCooldown = 86_400_000L;

    @ConfigValue(value = "roster-settings.max-roster-members", file = "menus.yml")
    private int maxRosterMembers = 15;

    @ConfigValue(value = "roster-settings.roster-menu.title", file = "menus.yml")
    private String rosterTitle = "&6Faction Roster";

    @ConfigValue(value = "shield-settings.pending-time", file = "menus.yml")
    private long shieldPendingTime = 60_000L;

    @ConfigValue(value = "shield-settings.shield-info.slot", file = "menus.yml")
    private int shieldInformationSlot = 48;

    @ConfigValue(value = "shield-settings.shield-disable.slot", file = "menus.yml")
    private int shieldDisableSlot = 50;

    @ConfigValue(value = "strike-settings.title", file = "menus.yml")
    private String strikeTitle = "Strike Info";

    @ConfigValue(value = "tntfill-settings.title", file = "menus.yml")
    private String tntFillTitle = "&6TNT Fill Menu";

    @ConfigValue(value = "tntfill-settings.rows", file = "menus.yml")
    private int tntFillRows = 1;

    @ConfigValue(value = "tntfill-settings.max-radius", file = "menus.yml")
    private int tntFillMaxRadius = 60;

    @ConfigValue(value = "tntfill-settings.radius-increments", file = "menus.yml")
    private int tntFillRadiusIncrement = 5;

    @ConfigValue(value = "tntfill-settings.strict-fill", file = "menus.yml")
    private boolean strictTntFill = true;

    @ConfigValue(value = "tntfill-settings.vault-info.slot", file = "menus.yml")
    private int tntVaultInformationSlot = 6;

    @ConfigValue(value = "tntfill-settings.tnt-fill.slot", file = "menus.yml")
    private int tntFillSlot = 2;

    @ConfigValue(value = "tntfill-settings.fill-radius.slot", file = "menus.yml")
    private int tntRadiusSlot = 4;

    @ConfigValue(value = "vault-settings.main.title", file = "menus.yml")
    private String vaultManagerTitle = "&6Faction Vaults";

    @ConfigValue(value = "vault-settings.main.rows", file = "menus.yml")
    private int vaultManagerRows = 3;

    @ConfigValue(value = "vault-settings.main.money.slot", file = "menus.yml")
    private int moneyVaultSlot = 11;

    @ConfigValue(value = "vault-settings.main.exp.slot", file = "menus.yml")
    private int expVaultSlot = 13;

    @ConfigValue(value = "vault-settings.main.tnt.slot", file = "menus.yml")
    private int tntVaultSlot = 15;

    @ConfigValue(value = "vault-settings.vault.title", file = "menus.yml")
    private String vaultTitle = "";

    @ConfigValue(value = "vault-settings.vault.rows", file = "menus.yml")
    private int vaultRows = 3;

    @ConfigValue(value = "vault-settings.vault.exp-increments", file = "menus.yml")
    private int expVaultIncrement = 10;

    @ConfigValue(value = "vault-settings.vault.money-increments", file = "menus.yml")
    private int moneyVaultIncrement = 100;

    @ConfigValue(value = "vault-settings.vault.tnt-increments", file = "menus.yml")
    private int tntVaultIncrement = 100;

    @ConfigValue(value = "vault-settings.vault.info.slot", file = "menus.yml")
    private int vaultInformationSlot = 4;

    @ConfigValue(value = "vault-settings.vault.add.slot", file = "menus.yml")
    private int vaultAddSlot = 10;

    @ConfigValue(value = "vault-settings.vault.remove.slot", file = "menus.yml")
    private int vaultRemoveSlot = 11;

    @ConfigValue(value = "vault-settings.vault.withdraw.slot", file = "menus.yml")
    private int vaultWithdrawSlot = 15;

    @ConfigValue(value = "vault-settings.vault.deposit.slot", file = "menus.yml")
    private int vaultDepositSlot = 16;

    @ConfigValue(value = "upgrade-settings.upgrade-menu.upgrades", file = "menus.yml",
            adapter = MenuAdapter.UpgradeItems.class, writeDefault = false)
    private List<MenuEntry.Upgrade> upgradeItems = Collections.emptyList();

    public int getCornerPanelRows(String key) {
        MenuEntry.CornerPanel panel = getCornerPanel(key);
        return panel == null ? cornerRows : panel.getRows();
    }

    public MenuEntry.CornerPanel getCornerPanel(String key) {
        for (MenuEntry.CornerPanel panel : cornerPanels) {
            if (panel.getId().equals(key)) return panel;
        }
        return null;
    }

    public int getAuditLogSlot(FactionAction action) {
        Integer slot = auditLogSlots.get(action);
        return slot == null ? -1 : slot;
    }
}
