package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.integration.placeholders.ClipPlaceholderAPIManager;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.competition.Standings;
import com.massivecraft.factions.modules.competition.TopHistory;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.tasks.FactionTopUpdate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompetitionTest extends GameplayTest {

    private PlayerMock leader;
    private MemoryFaction home;
    private MemoryFaction other;

    @BeforeEach
    void prepare() {
        leader = player("Alice", Permission.CREATE, Permission.MENU, Permission.FTOP, Permission.RAIDS);
        home = (MemoryFaction) create(leader, "Ember");
        other = (MemoryFaction) Factions.getInstance().createFaction();
        other.setTag("Sky");
    }

    private void score(Faction team, long amount) {
        FactionValue value = new FactionValue(team);
        value.setLastCheckTimeStamp(GameTime.millis());
        value.setLastCheckValue(amount);
        ValueData.put(team.getId(), value);
    }

    @Test
    void newFactionJoinsTheNextScanWithoutDiscardingTheCurrentRound() {
        FactionTopUpdate.start();
        server.getScheduler().performOneTick();
        MemoryFaction newcomer = (MemoryFaction) create(player("Bob", Permission.CREATE), "River");
        server.getScheduler().performTicks(80);
        assertEquals(1, home.getTopHistory().recent(5).size());
        assertEquals(1, other.getTopHistory().recent(5).size());
        assertTrue(newcomer.getTopHistory().isEmpty());

        advance(Duration.ofMinutes(30));
        FactionTopUpdate.start();
        server.getScheduler().performTicks(80);
        assertEquals(2, home.getTopHistory().recent(5).size());
        assertEquals(1, newcomer.getTopHistory().recent(5).size());
    }

    @Test
    void backwardsScansCannotCreditOverlappingLeadershipIntervals() {
        Standings board = new Standings();
        FactionTopSettings rules = AtlasConfig.getInstance().getFactionTop();
        score(home, 500);
        score(other, 200);
        long start = GameTime.millis();
        long minute = Duration.ofMinutes(1).toMillis();
        for (int offset : new int[]{0, 30, 15, 25, 45}) {
            board.record(rules, start + offset * minute, List.of(home, other));
        }
        TopHistory history = home.getTopHistory();
        assertEquals(3, history.recent(10).size());
        assertEquals(30 * minute, history.summary(2700).getLeadMillis());
        board.record(rules, start + 60 * minute, List.of(home, other));
        assertEquals(45 * minute, history.summary(2700).getLeadMillis());
    }

    @Test
    void aSavedFutureSampleBlocksTheWholeRoundUntilTheClockCatchesUp() {
        Standings board = new Standings();
        FactionTopSettings rules = AtlasConfig.getInstance().getFactionTop();
        long now = GameTime.millis();
        other.getTopHistory().record(now + 1000, 100, 1, 0, 10);
        score(home, 500);
        score(other, 200);
        board.record(rules, now, List.of(home, other));
        assertTrue(home.getTopHistory().isEmpty());
        board.record(rules, now + 2000, List.of(home, other));
        assertEquals(0, home.getTopHistory().summary(2700).getLeadMillis());
        assertEquals(2, other.getTopHistory().recent(10).size());
    }

    @Test
    void competitionBackRechecksRestrictionsAfterTheClick() {
        Set<String> previous = Conf.wildernessDenyCommands;
        try {
            dispatch(leader, "top menu");
            Menu board = Menu.getMenu(leader);
            assertTrue(board.execute(49, null));
            Conf.wildernessDenyCommands = Set.of("/f menu");
            server.getScheduler().performTicks(2);
            assertSame(board, Menu.getMenu(leader));
            dispatch(leader, "raids");
            assertFalse(Menu.getMenu(leader).execute(49, null));
        } finally {
            Conf.wildernessDenyCommands = previous;
        }
    }

    @Test
    void permanentRestrictionsHideOnlyBlockedCompetitionDestinations() {
        Set<String> previous = Conf.permanentFactionMemberDenyCommands;
        try {
            home.setPermanent(true);
            Conf.permanentFactionMemberDenyCommands = Set.of("factions menu", "f raids history");
            dispatch(leader, "raids");
            Menu raids = Menu.getMenu(leader);
            assertFalse(raids.execute(49, null));
            assertFalse(raids.execute(47, null));
            assertTrue(raids.execute(51, null));
            server.getScheduler().performTicks(2);
            assertTrue(Menu.getMenu(leader).getInventory().getItem(22).getItemMeta()
                    .getDisplayName().contains("completed raids"));
        } finally {
            Conf.permanentFactionMemberDenyCommands = previous;
        }
    }

    @Test
    void completeScanCreatesSamplesAndIncompleteCycleDoesNotAdvanceHistory() {
        FactionTopUpdate.start();
        server.getScheduler().performTicks(80);
        assertEquals(1, home.getTopHistory().recent(5).size());
        assertEquals(0, home.getTopHistory().summary(2700).getLatest().getScore());
        assertEquals(1, other.getTopHistory().recent(5).size());
        advance(Duration.ofMinutes(30));
        ValueData.get(other.getId()).setScanIncomplete(true);
        new Standings().record(AtlasConfig.getInstance().getFactionTop(), GameTime.millis(), List.of(home, other));
        assertEquals(1, home.getTopHistory().recent(5).size());
    }

    @Test
    void tiesGapsAndRestartsNeverEarnUnverifiedTimeAndGrowthUsesOlderSamples() {
        Standings board = new Standings();
        FactionTopSettings rules = AtlasConfig.getInstance().getFactionTop();
        score(home, 500);
        score(other, 200);
        board.record(rules, GameTime.millis(), List.of(home, other));
        advance(Duration.ofMinutes(30));
        score(home, 600);
        board.record(rules, GameTime.millis(), List.of(home, other));
        advance(Duration.ofMinutes(30));
        score(other, 600);
        board.record(rules, GameTime.millis(), List.of(home, other));
        TopHistory history = home.getTopHistory();
        assertEquals(100, history.summary(2700).getHour());
        assertNull(history.summary(2700).getDay());
        assertEquals(1800000L, history.summary(2700).getLeadMillis());
        advance(Duration.ofMinutes(30));
        score(home, 800);
        board.record(rules, GameTime.millis(), List.of(home, other));
        advance(Duration.ofHours(23));
        board.record(rules, GameTime.millis(), List.of(home, other));
        assertNull(history.summary(2700).getHour());
        assertEquals(200, history.summary(2700).getDay());
        advance(Duration.ofMinutes(10));
        board.reset();
        board.record(rules, GameTime.millis(), List.of(home, other));
        assertEquals(1800000L, history.summary(2700).getLeadMillis());
        advance(Duration.ofMinutes(10));
        score(home, 300);
        board.record(rules, GameTime.millis(), List.of(home, other));
        assertEquals(-1, history.summary(2700).getMovement());
        assertEquals(800, history.summary(2700).getPeak());
        ClipPlaceholderAPIManager api = new ClipPlaceholderAPIManager();
        assertEquals("800", api.onRequest(leader, "faction_top_peak"));
        assertEquals("30", api.onRequest(leader, "faction_top_lead_minutes"));
    }

    @Test
    void dashboardComparisonDrilldownAndReloadPreserveLegacyTop() {
        score(home, 250);
        score(other, 900);
        new Standings().record(AtlasConfig.getInstance().getFactionTop(), GameTime.millis(), List.of(home, other));
        dispatch(leader, "top");
        assertNull(Menu.getMenu(leader));
        dispatch(leader, "menu");
        assertTrue(Menu.getMenu(leader).execute(32, null));
        server.getScheduler().performTicks(2);
        Menu menu = Menu.getMenu(leader);
        assertEquals(MenuType.TOP_HISTORY, menu.getType());
        assertTrue(menu.getInventory().getItem(0).getItemMeta().getDisplayName().contains("Sky"));
        assertTrue(menu.execute(0, null));
        assertTrue(menu.getInventory().getItem(0).getItemMeta().getLore().toString().contains("900"));
        dispatch(leader, "top compare Sky");
        assertTrue(Menu.getMenu(leader).getInventory().getItem(1).getItemMeta().getDisplayName().contains("Ember"));
        dispatch(leader, "top history Sky");
        menu = Menu.getMenu(leader);
        ConfigurationTestFiles.set(plugin, "factions.yml", "factiontop-settings.history.enabled", false);
        AtlasConfig.getInstance().reload();
        menu.menuUpdate().run();
        assertNull(Menu.getMenu(leader));
        dispatch(leader, "top menu");
        assertNull(Menu.getMenu(leader));
        assertFalse(home.getTopHistory().isEmpty());
    }

    @Test
    void customBoardOpensOnTopAndDoesNotInventMissingComparisonValues() {
        long now = GameTime.millis();
        String prefix = "factiontop-settings.history.";
        ConfigurationTestFiles.set(plugin, "factions.yml", prefix + "open-menu", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", prefix + "payout-at", now + 60000L);
        ConfigurationTestFiles.set(plugin, "factions.yml", prefix + "categories", List.of("peak", "day"));
        AtlasConfig.getInstance().reload();
        home.getTopHistory().record(now, 100, 1, 0, 5);
        dispatch(leader, "top");
        Menu menu = Menu.getMenu(leader);
        assertEquals(MenuType.TOP_HISTORY, menu.getType());
        assertTrue(menu.getInventory().getItem(47).getItemMeta().getDisplayName().contains("1 Min"));
        advance(Duration.ofMinutes(1));
        menu.menuUpdate().run();
        assertTrue(menu.getInventory().getItem(47).getItemMeta().getDisplayName().contains("Due"));
        dispatch(leader, "top compare Sky");
        menu = Menu.getMenu(leader);
        assertTrue(menu.getInventory().getItem(1).getItemMeta().getLore().toString().contains("No measurement"));
        assertTrue(menu.execute(51, null));
        assertTrue(menu.getInventory().getItem(0).getItemMeta().getLore().toString().contains("Daily growth"));
        FactionTopSettings previous = AtlasConfig.getInstance().getFactionTop();
        ConfigurationTestFiles.set(plugin, "factions.yml", prefix + "categories", List.of("bad-key"));
        AtlasConfig.getInstance().reload();
        assertSame(previous, AtlasConfig.getInstance().getFactionTop());
    }

    @Test
    void raidReportsRequireMembershipAndPermissionAndRespectTheMasterSwitch() {
        PlayerMock viewer = player("Visitor");
        member(viewer).setFaction(home, false);
        viewer.addAttachment(plugin, Permission.RAIDS.node, false);
        dispatch(viewer, "raids");
        assertNull(Menu.getMenu(viewer));
        dispatch(leader, "menu");
        assertTrue(Menu.getMenu(leader).execute(30, null));
        server.getScheduler().performTicks(2);
        assertEquals(MenuType.RAID_REPORTS, Menu.getMenu(leader).getType());
        dispatch(leader, "raids stats");
        Menu menu = Menu.getMenu(leader);
        assertTrue(menu.getInventory().getItem(22).getItemMeta().getDisplayName().contains("completed raids"));
        ConfigurationTestFiles.set(plugin, "factions.yml", "raid-reports.enabled", false);
        AtlasConfig.getInstance().reload();
        menu.menuUpdate().run();
        assertNull(Menu.getMenu(leader));
        home.startRaidTimer(other);
        assertTrue(home.isRaidTimerActive());
        home.endRaidTimer();
        assertTrue(home.getRaidReports().isEmpty());
    }
}
