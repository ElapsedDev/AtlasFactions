package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.listeners.FactionsPlayerListener;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionBankAction;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.permissions.PermissionAttachment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.Collections;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE, Permission.MENU, Permission.ACTIVITY, Permission.CONTRIBUTIONS);
        faction = create(leader, "Ember");
    }

    @Test
    void shortcutsRecheckTerritoryRestrictionsAfterTheClick() {
        Set<String> previous = Conf.warzoneDenyCommands;
        try {
            Conf.warzoneDenyCommands = Collections.singleton("F ACTIVITY");
            dispatch(leader, "menu");
            Menu dashboard = Menu.getMenu(leader);
            assertTrue(dashboard.execute(10, null));
            Board.getInstance().setFactionAt(Factions.getInstance().getWarZone(), new FLocation(leader));
            assertTrue(FactionsPlayerListener.preventCommand("/f activity", leader));
            ticks(2);
            assertSame(dashboard, Menu.getMenu(leader));
            assertFalse(dashboard.execute(10, null));
            member(leader).setIsAdminBypassing(true);
            dashboard.menuUpdate().run();
            assertTrue(dashboard.execute(10, null));
            ticks(2);
            assertEquals(MenuType.ACTIVITY, Menu.getMenu(leader).getType());
        } finally {
            Conf.warzoneDenyCommands = previous;
        }
    }

    @Test
    void wildernessAndAlliedRestrictionsWorkWithoutOtherDenyLists() {
        Set<String> wilderness = Conf.wildernessDenyCommands;
        Set<String> ally = Conf.territoryAllyDenyCommands;
        Set<String> neutral = Conf.territoryNeutralDenyCommands;
        Set<String> enemy = Conf.territoryEnemyDenyCommands;
        Set<String> warzone = Conf.warzoneDenyCommands;
        Set<String> permanent = Conf.permanentFactionMemberDenyCommands;
        try {
            Conf.territoryNeutralDenyCommands = Collections.emptySet();
            Conf.territoryEnemyDenyCommands = Collections.emptySet();
            Conf.warzoneDenyCommands = Collections.emptySet();
            Conf.permanentFactionMemberDenyCommands = Collections.emptySet();
            Conf.territoryAllyDenyCommands = Collections.emptySet();
            Conf.wildernessDenyCommands = Collections.singleton("/f activity");
            assertTrue(FactionsPlayerListener.preventCommand("/f activity", leader));
            dispatch(leader, "menu");
            Menu dashboard = Menu.getMenu(leader);
            assertFalse(dashboard.execute(10, null));

            Conf.wildernessDenyCommands = Collections.emptySet();
            Conf.territoryAllyDenyCommands = Collections.singleton("f contributions");
            Faction other = Factions.getInstance().createFaction();
            faction.setRelationWish(other, Relation.ALLY);
            other.setRelationWish(faction, Relation.ALLY);
            Board.getInstance().setFactionAt(other, new FLocation(leader));
            assertTrue(FactionsPlayerListener.preventCommand("/f contributions", leader));
            assertFalse(FactionsPlayerListener.preventCommand("/f activity", leader));
            messages(leader);
            dashboard.menuUpdate().run();
            assertEquals("", messages(leader));
            assertFalse(dashboard.execute(11, null));
            assertTrue(dashboard.execute(10, null));
        } finally {
            Conf.wildernessDenyCommands = wilderness;
            Conf.territoryAllyDenyCommands = ally;
            Conf.territoryNeutralDenyCommands = neutral;
            Conf.territoryEnemyDenyCommands = enemy;
            Conf.warzoneDenyCommands = warzone;
            Conf.permanentFactionMemberDenyCommands = permanent;
        }
    }

    @Test
    void permanentFactionRestrictionsApplyToShortcutsAndBackButtons() {
        Set<String> previous = Conf.permanentFactionMemberDenyCommands;
        try {
            faction.setPermanent(true);
            Conf.permanentFactionMemberDenyCommands = Collections.singleton("/f contributions");
            assertTrue(FactionsPlayerListener.preventCommand("f contributions", leader));
            dispatch(leader, "menu");
            assertFalse(Menu.getMenu(leader).execute(11, null));
            dispatch(leader, "activity");
            Conf.permanentFactionMemberDenyCommands = Collections.singleton("factions menu");
            Menu activity = Menu.getMenu(leader);
            activity.menuUpdate().run();
            assertFalse(activity.execute(49, null));
        } finally {
            Conf.permanentFactionMemberDenyCommands = previous;
        }
    }

    @Test
    void revokedAccessDefersClosingUntilAfterTheClick() {
        dispatch(leader, "activity");
        Menu activity = Menu.getMenu(leader);
        plugin.setLocked(true);
        clickFooter(47);
        assertSame(activity, Menu.getMenu(leader));
        ticks(2);
        assertNull(Menu.getMenu(leader));
    }

    @Test
    void deferredCloseLeavesAReplacementMenuAlone() {
        dispatch(leader, "activity");
        Menu activity = Menu.getMenu(leader);
        plugin.setLocked(true);
        clickFooter(51);
        assertSame(activity, Menu.getMenu(leader));
        plugin.setLocked(false);
        dispatch(leader, "menu");
        Menu replacement = Menu.getMenu(leader);
        assertEquals(MenuType.DASHBOARD, replacement.getType());
        ticks(2);
        assertSame(replacement, Menu.getMenu(leader));
    }

    private void clickFooter(int slot) {
        InventoryClickEvent event = new InventoryClickEvent(leader.getOpenInventory(),
                InventoryType.SlotType.CONTAINER, slot, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }

    @Test
    void firstLoginInTheConfiguredStartingFactionAppearsImmediately() {
        String previous = Conf.newPlayerStartingFactionID;
        try {
            Conf.newPlayerStartingFactionID = faction.getId();
            FPlayer bob = member(player("Bob"));
            assertSame(faction, bob.getFaction());
            assertTrue(faction.getFPlayers().contains(bob));
            dispatch(leader, "activity");
            assertTrue(title(Menu.getMenu(leader), 1).contains("Bob"));
        } finally {
            Conf.newPlayerStartingFactionID = previous;
        }
    }

    @Test
    void aTransferDuringVisibilityChecksCannotExposeAnotherFactionsScores() {
        Faction other = Factions.getInstance().createFaction();
        PlayerMock bob = player("Bob");
        FPlayer moving = new MemoryFPlayer(bob.getUniqueId().toString()) {
            @Override
            public boolean isOnlineAndVisibleTo(Player viewer) {
                setFaction(other, false);
                return true;
            }

            @Override
            public void remove() {
                throw new UnsupportedOperationException();
            }
        };
        moving.setFaction(other, false);
        MemberActivity.record(moving, ActivityMetric.MONEY_IN, 42.75);
        moving.setFaction(faction, false);
        dispatch(leader, "contributions");
        assertSame(other, moving.getFaction());
        Menu ranking = Menu.getMenu(leader);
        assertTrue(title(ranking, 0).contains("Alice"));
        assertFalse(title(ranking, 1).contains("Bob"));
    }

    @Test
    void shortcutsUseLiveAccessAndNeverRunAfterTheViewerChangesFaction() {
        PlayerMock viewer = player("Bob", Permission.MENU, Permission.ACTIVITY, Permission.CONTRIBUTIONS);
        dispatch(viewer, "menu");
        assertNull(Menu.getMenu(viewer));
        member(viewer).setFaction(faction, false);
        member(viewer).setRole(Role.NORMAL);
        faction.setPermission(Role.NORMAL, PermissableAction.VAULT, Access.DENY);
        dispatch(viewer, "contributions");
        assertNull(Menu.getMenu(viewer));
        dispatch(viewer, "menu");
        Menu dashboard = Menu.getMenu(viewer);
        assertNotNull(dashboard);
        assertFalse(dashboard.execute(11, null));
        assertFalse(dashboard.execute(16, null));
        assertTrue(dashboard.execute(10, null));
        PermissionAttachment grants = viewer.addAttachment(plugin, Permission.ACTIVITY.node, false);
        ticks(2);
        assertSame(dashboard, Menu.getMenu(viewer));
        assertFalse(dashboard.execute(10, null));

        grants.setPermission(Permission.ACTIVITY.node, true);
        member(viewer).setRole(Role.MODERATOR);
        dashboard.menuUpdate().run();
        assertTrue(dashboard.execute(11, null));
        member(viewer).setFaction(Factions.getInstance().createFaction(), false);
        ticks(2);
        assertNull(Menu.getMenu(viewer));
    }

    @Test
    void includingAltsStillRequiresAccessToTheAltList() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "member-stats.include-alts", true);
        AtlasConfig.getInstance().reload();
        PlayerMock viewer = player("Bob", Permission.ACTIVITY);
        member(viewer).setFaction(faction, false);
        member(viewer).setRole(Role.NORMAL);
        FPlayer alt = member(player("Aaron"));
        alt.setAlt(true);
        alt.setFaction(faction, true);
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.ALT_LIST, Access.DENY));
        dispatch(viewer, "activity");
        Menu activity = Menu.getMenu(viewer);
        assertTrue(title(activity, 0).contains("Alice"));
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.ALT_LIST, Access.ALLOW));
        activity.menuUpdate().run();
        assertTrue(title(activity, 0).contains("Aaron"));
    }

    @ParameterizedTest
    @CsvSource({"12, MISSION", "14, FACTION_UPGRADE", "15, FACTION_SHOP", "16, VAULT_MAIN",
            "20, FACTION_WARPS", "21, SHIELDS", "23, AUDIT_LOG_PANEL", "24, FACTION_SETTINGS"})
    void shortcutsOpenTheExistingCommandMenus(int slot, MenuType expected) {
        leader.setOp(true);
        dispatch(leader, "menu");
        Menu dashboard = Menu.getMenu(leader);
        assertTrue(dashboard.execute(slot, null));
        assertSame(dashboard, Menu.getMenu(leader));
        ticks(2);
        Menu target = Menu.getMenu(leader);
        assertEquals(expected, target.getType());
        assertEquals(target.getInventory(), leader.getOpenInventory().getTopInventory());
    }

    @Test
    void navigationShowsSeparateViewsAndRechecksTheLockOnRefresh() {
        advance(Duration.ofMinutes(12));
        dispatch(leader, "menu");
        Menu dashboard = Menu.getMenu(leader);
        assertTrue(title(dashboard, 4).contains("Ember"));
        assertTrue(dashboard.execute(10, null));
        ticks(2);
        Menu activity = Menu.getMenu(leader);
        assertEquals(MenuType.ACTIVITY, activity.getType());
        assertTrue(lore(activity, 0).contains("12 Min"));
        assertTrue(lore(activity, 0).contains("Online"));
        assertFalse(lore(activity, 0).contains("Money"));
        assertTrue(activity.execute(49, null));
        ticks(2);
        assertEquals(MenuType.DASHBOARD, Menu.getMenu(leader).getType());
        assertTrue(Menu.getMenu(leader).execute(11, null));
        ticks(2);
        Menu contributions = Menu.getMenu(leader);
        assertEquals(MenuType.CONTRIBUTIONS, contributions.getType());
        plugin.setLocked(true);
        contributions.menuUpdate().run();
        assertNull(Menu.getMenu(leader));
    }

    @Test
    void layoutReloadHidesDisabledCommandsAndReplacesOldButtons() {
        dispatch(leader, "menu");
        Menu old = Menu.getMenu(leader);
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.rows", 2);
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.shortcuts.activity.slot", 2);
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.shortcuts.activity.title", "&bCustom activity");
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.shortcuts.mission.enabled", false);
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.contributions", false);
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.vault", false);
        AtlasConfig.getInstance().reload();
        old.menuUpdate().run();
        assertNull(Menu.getMenu(leader));
        dispatch(leader, "contributions");
        assertNull(Menu.getMenu(leader));
        dispatch(leader, "menu");
        Menu current = Menu.getMenu(leader);
        assertEquals(18, current.getInventory().getSize());
        assertEquals("Custom activity", title(current, 2));
        for (int slot : new int[] {10, 11, 12, 16}) assertFalse(current.execute(slot, null));
    }

    @Test
    void rankingPagesShrinkWhenAMemberLeavesAndExcludeAltsAndHiddenPlayers() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.stats.rows", 2);
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.stats.player-heads", false);
        AtlasConfig.getInstance().reload();
        FPlayer last = null;
        for (int i = 1; i <= 9; i++) {
            last = member(player("Member" + i));
            last.setFaction(faction, false);
        }
        PlayerMock hidden = player("Aardvark");
        member(hidden).setFaction(faction, false);
        leader.hidePlayer(plugin, hidden);
        FPlayer alt = member(player("Alt"));
        alt.setAlt(true);
        alt.setFaction(faction, true);
        dispatch(leader, "playtime");
        Menu activity = Menu.getMenu(leader);
        assertEquals(Material.PAPER, activity.getInventory().getItem(0).getType());
        assertTrue(title(activity, 0).contains("Alice"));
        assertTrue(title(activity, 8).contains("Member8"));
        assertTrue(activity.execute(17, null));
        assertTrue(title(activity, 0).contains("Member9"));
        last.resetFactionData();
        activity.menuUpdate().run();
        assertTrue(title(activity, 0).contains("Alice"));
        assertFalse(activity.execute(9, null));
        assertFalse(activity.execute(17, null));
    }

    @Test
    void contributionSortingUsesTheSelectedPeriodAndExactDepositsWithoutLeakingDisabledMetrics() {
        PlayerMock bob = player("Bob");
        member(bob).setFaction(faction, false);
        transfer(bob, 2.25, true);
        advance(Duration.ofHours(13));
        transfer(leader, 1.50, true);
        transfer(leader, 4.75, false);
        dispatch(leader, "contributions");
        Menu menu = Menu.getMenu(leader);
        assertTrue(title(menu, 0).contains("Bob"));
        assertTrue(lore(menu, 0).contains("2.25"));
        assertTrue(menu.execute(51, null));
        assertTrue(title(menu, 0).contains("Alice"));
        assertTrue(lore(menu, 0).contains("1.5 / 4.75"));
        assertTrue(menu.execute(47, null));
        assertTrue(lore(menu, 0).contains("Season"));
        assertTrue(menu.execute(47, null));
        assertTrue(lore(menu, 0).contains("Today"));
        assertFalse(lore(menu, 1).contains("2.25"));

        ConfigurationTestFiles.set(plugin, "factions.yml", "member-stats.metrics", Collections.singletonList("money-in"));
        AtlasConfig.getInstance().reload();
        dispatch(leader, "contributions");
        menu = Menu.getMenu(leader);
        assertTrue(lore(menu, 1).contains("1.5 / -"));
        assertFalse(lore(menu, 1).contains("4.75"));
        assertTrue(menu.execute(51, null));
        assertTrue(title(menu, 51).contains("Name"));
    }

    private void transfer(PlayerMock player, double amount, boolean deposit) {
        Records.getInstance().addRecord(faction, FactionAction.BANK,
                new FactionBankAction(player, amount, deposit, FactionBankAction.Type.MONEY));
    }

    private String title(Menu menu, int slot) {
        return ChatColor.stripColor(menu.getInventory().getItem(slot).getItemMeta().getDisplayName());
    }

    private String lore(Menu menu, int slot) {
        return ChatColor.stripColor(String.join(" ", menu.getInventory().getItem(slot).getItemMeta().getLore()));
    }
}
