package com.massivecraft.factions.item;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Built-in item keys. Constants describe an item's purpose rather than its configured material.
 */
@Getter
@RequiredArgsConstructor
public enum ItemIcons implements ItemKey {

    CONFIRM("buttons.confirm-button"),
    DENY("buttons.deny-button"),
    PREVIOUS_PAGE("buttons.previous-button"),
    NEXT_PAGE("buttons.next-button"),
    NO_PAGE("buttons.no-page"),
    GO_BACK("buttons.go-back"),

    RAID_REPORT("dashboard.stats.raid-report"),
    RAID_MILESTONE("dashboard.stats.raid-milestone"),
    RAID_PARTICIPANT("dashboard.stats.raid-participant"),
    RAID_STATS("dashboard.stats.raid-stats"),
    TOP_ROW("dashboard.stats.top-row"),
    TOP_SAMPLE("dashboard.stats.top-sample"),
    TOP_UNRANKED("dashboard.stats.top-unranked"),
    COMPETITION_EMPTY("dashboard.stats.no-records"),
    DASHBOARD_FILL("dashboard.fill"),
    LEVEL_SUMMARY("dashboard.stats.level-summary"),
    LEVEL_ENTRY("dashboard.stats.level-entry"),
    ACHIEVEMENT_ENTRY("dashboard.stats.achievement-entry"),
    ACHIEVEMENTS_EMPTY("dashboard.stats.no-achievements"),
    PERK_ENTRY("dashboard.stats.perk-entry"),
    PERKS_EMPTY("dashboard.stats.no-active-perks"),
    QUEST_ENTRY("dashboard.stats.quest-entry"),
    ACTIVITY_ENTRY("dashboard.stats.activity"),
    CONTRIBUTIONS_ENTRY("dashboard.stats.contributions"),
    CHECK_HISTORY_ENTRY("dashboard.stats.check-history"),
    CHECK_RANKING_ENTRY("dashboard.stats.check-ranking"),
    CHECK_HISTORY_EMPTY("dashboard.stats.no-checks"),
    ALERT_ENTRY("dashboard.stats.alert"),
    ALERT_HISTORY_EMPTY("dashboard.stats.no-alerts"),
    STATS_EMPTY("dashboard.stats.empty"),

    CONFIRM_DISBAND("confirm-items.disband"),
    CONFIRM_UNCLAIM_ALL("confirm-items.unclaimall"),

    ALT_MENU_LIST_ENTRY("alt-settings.alt-menu.list-entry"),
    ALT_MENU_EMPTY("alt-settings.alt-menu.empty"),
    ALT_MENU_PLAYER("alt-settings.alt-menu.alt-item"),
    ALT_MENU_TELEPORT_CONFIRM("alt-settings.alt-menu.teleport-confirm"),
    ALT_MENU_KICK_CONFIRM("alt-settings.alt-menu.kick-confirm"),
    ALT_MENU_FILL("alt-settings.alt-menu.fill"),

    SHOP_FILL("shop-settings.fill"),
    CORNER_FILL("corner-settings.fill-item"),
    FLY_PARTICLE_DISABLE("fly-settings.particle-menu.disable"),
    FLY_PARTICLE_FILL("fly-settings.particle-menu.fill"),
    INVENTORY_SEE_HEALTH("inventorysee-settings.items.health"),
    INVENTORY_SEE_HUNGER("inventorysee-settings.items.hunger"),
    AUDIT_LOG_FILL("log-settings.FILL"),
    AUDIT_LOG_RAID("log-settings.RAID.log-item"),
    MISSION_DISABLE("mission-settings.disable-button"),
    MISSION_RANDOM("mission-settings.random"),
    PERMISSION_ACCESS_ALLOW("perm-settings.indicator-item.allow"),
    PERMISSION_ACCESS_DENY("perm-settings.indicator-item.deny"),
    PERMISSION_FILL("perm-settings.fill-item"),
    RAID_CLAIM("raidclaims-settings.claim-item"),
    RAID_CLAIM_SHOWCASE("raidclaims-settings.claim-showcase"),
    RAID_INFORMATION("raidclaims-settings.information-item"),
    RAID_LIST("raidclaims-settings.list-item"),
    RAID_CONTROL("raidtimer-settings.raid-controler-item"),
    ROSTER_FILL("roster-settings.roster-menu.fill"),
    ROSTER_PLAYER("roster-settings.roster-menu.roster-item"),
    SHIELD_CONFIRM("shield-settings.shield-confirm"),
    SHIELD_DISABLE("shield-settings.shield-disable"),
    SHIELD_PENDING("shield-settings.shield-pending"),
    SHIELD_SET("shield-settings.shield-set"),
    SHIELD_SHOWCASE("shield-settings.shield-showcase"),
    SHIELD_INFORMATION_PENDING("shield-settings.shield-info.shield-pending"),
    SHIELD_INFORMATION_NONE("shield-settings.shield-info.no-pending"),
    STRIKE_FILL("strike-settings.fill-item"),
    STRIKE_INFORMATION("strike-settings.info-item"),
    TNT_FILL_ACTION("tntfill-settings.tnt-fill"),
    TNT_FILL_INFORMATION("tntfill-settings.vault-info"),
    TNT_FILL_RADIUS("tntfill-settings.fill-radius"),
    UPGRADE_FILL("upgrade-settings.upgrade-menu.FILL"),
    VAULT_ADD("vault-settings.vault.add"),
    VAULT_DEPOSIT("vault-settings.vault.deposit"),
    VAULT_EXP("vault-settings.main.exp"),
    VAULT_INFORMATION("vault-settings.vault.info"),
    VAULT_MONEY("vault-settings.main.money"),
    VAULT_REMOVE("vault-settings.vault.remove"),
    VAULT_TNT("vault-settings.main.tnt"),
    VAULT_WITHDRAW("vault-settings.vault.withdraw"),
    WARP_EMPTY("warp-settings.warp-menu.empty"),
    WARP_FILL("warp-settings.warp-menu.fill"),
    WARP_ICON_CONFIRM("warp-settings.icon-menu.confirm"),
    WARP_ICON_FILL("warp-settings.icon-menu.fill"),
    WARP_ICON_OPTION("warp-settings.icon-menu.icon-item"),
    WARP_DEFAULT("warp-settings.warp-menu.item");

    private final String path;
}
