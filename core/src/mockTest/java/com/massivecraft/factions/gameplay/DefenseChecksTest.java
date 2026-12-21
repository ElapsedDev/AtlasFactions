package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.permissions.PermissionAttachment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefenseChecksTest extends GameplayTest {

    private PlayerMock alice;
    private PlayerMock bob;
    private MemoryFaction faction;
    private DefenseChecks checks;
    private Location base;
    private Location buffer;

    @BeforeEach
    void setUp() {
        alice = player("Alice", Permission.CREATE, Permission.MENU, Permission.CHECK, Permission.CHECK_WALLS,
                Permission.CHECK_BUFFERS, Permission.CHECKS, Permission.CHECKS_TOP, Permission.CONTRIBUTIONS);
        faction = (MemoryFaction) create(alice, "Ember");
        bob = player("Bob", Permission.CHECK, Permission.CHECK_WALLS, Permission.CHECK_BUFFERS);
        member(bob).setFaction(faction, false);
        member(bob).setRole(Role.NORMAL);
        checks = faction.getDefenseChecks();
        base = new Location(alice.getWorld(), -17, 70, -1);
        buffer = base.clone().add(16, 0, 0);
        Board.getInstance().setFactionAt(faction, new FLocation(base));
        Board.getInstance().setFactionAt(faction, new FLocation(buffer));
        faction.setBaseRegion(new Region());
        faction.getBaseRegion().addClaim(new FLocation(base));
        alice.teleport(base);
        bob.teleport(base);
        messages(alice);
        messages(bob);
    }

    @Test
    void locationsUseLiveClaimsAndTheConfiguredRadius() {
        dispatch(alice, "check buffers");
        alice.teleport(buffer);
        dispatch(alice, "check walls");
        Location distant = base.clone().add(16 * 11, 0, 0);
        Board.getInstance().setFactionAt(faction, new FLocation(distant));
        alice.teleport(distant);
        dispatch(alice, "check buffers");
        assertTrue(checks.history().isEmpty());
        set("buffer-checks.radius-chunks", 11);
        reload();
        dispatch(alice, "check buffers");
        assertEquals(1, total(alice, "buffer-checks"));

        Board.getInstance().setFactionAt(Factions.getInstance().createFaction(), new FLocation(base));
        faction.getBaseRegion().addClaim(new FLocation(base));
        alice.teleport(base);
        dispatch(alice, "check walls");
        advance(Duration.ofMinutes(1));
        alice.teleport(buffer);
        dispatch(alice, "check buffers");
        assertEquals(1, checks.history().size());
        assertEquals(0, total(alice, "wall-checks"));
    }

    @Test
    void unclaimCannotInvalidateAnInProgressBaseScan() {
        Region region = faction.getBaseRegion();
        Set<?> scan = region.snapshotClaims();
        Board.getInstance().removeAt(new FLocation(base));
        assertEquals(1, scan.size());
        assertTrue(region.isEmpty());
        assertFalse(CheckType.BUFFERS.accepts(faction, new FLocation(buffer), AtlasConfig.getInstance().getChecks()));
    }

    @Test
    void cooldownIsSharedByMembersButIndependentBetweenTypes() {
        dispatch(alice, "check walls");
        dispatch(bob, "check walls");
        assertTrue(messages(bob).contains("again in"));
        bob.teleport(buffer);
        dispatch(bob, "check buffers");
        bob.teleport(base);
        advance(Duration.ofSeconds(59));
        dispatch(bob, "check walls");
        assertEquals(0, total(bob, "wall-checks"));
        advance(Duration.ofSeconds(1));
        dispatch(bob, "check walls");
        assertEquals(1, total(bob, "wall-checks"));
        assertEquals(1, total(alice, "wall-checks"));
        assertEquals(1, total(bob, "buffer-checks"));
        List<DefenseChecks.Entry> history = checks.history();
        assertEquals(3, history.size());
        assertEquals(member(bob).getId(), history.get(0).getMemberId());
        assertEquals(CheckType.BUFFERS, history.get(1).getType());
        assertEquals(member(alice).getId(), history.get(2).getMemberId());
        dispatch(alice, "contributions");
        assertTrue(lore(0).contains("Walls 1 / Buffers 0"));
        assertTrue(lore(1).contains("Walls 1 / Buffers 1"));
    }

    @Test
    void dashboardShowsBothClocksAndRechecksPermissionsAndMembershipAtExecution() {
        dispatch(alice, "menu");
        assertTrue(menu().execute(22, null));
        ticks(2);
        assertEquals(MenuType.CHECK, menu().getType());
        assertTrue(lore(10).contains("15 Min"));
        assertTrue(lore(12).contains("30 Min"));
        assertTrue(menu().execute(10, null));
        PermissionAttachment grants = alice.addAttachment(plugin, Permission.CHECK_WALLS.node, false);
        ticks(2);
        assertTrue(checks.history().isEmpty());
        assertFalse(menu().execute(10, null));
        grants.setPermission(Permission.CHECK_WALLS.node, true);
        menu().menuUpdate().run();
        assertTrue(menu().execute(10, null));
        ticks(2);
        assertTrue(lore(10).contains("Alice"));
        assertTrue(menu().execute(14, null));
        ticks(2);
        assertEquals(MenuType.CHECK_HISTORY, menu().getType());
        assertTrue(menu().execute(49, null));
        ticks(2);
        assertTrue(menu().execute(16, null));
        ticks(2);
        assertEquals(MenuType.CHECK_RANKINGS, menu().getType());
        assertTrue(menu().execute(49, null));
        ticks(2);
        advance(Duration.ofMinutes(1));
        assertTrue(menu().execute(10, null));
        member(alice).setFaction(Factions.getInstance().createFaction(), false);
        ticks(2);
        assertNull(menu());
        assertEquals(1, checks.history().size());
        assertEquals(0, total(alice, "wall-checks"));
    }

    @Test
    void commandRestrictionsAlsoProtectNestedButtons() {
        Set<String> previous = Conf.permanentFactionMemberDenyCommands;
        try {
            faction.setPermanent(true);
            dispatch(alice, "check");
            assertTrue(menu().execute(10, null));
            Conf.permanentFactionMemberDenyCommands = Collections.singleton("/f check walls");
            ticks(2);
            assertFalse(menu().execute(10, null));
            assertTrue(checks.history().isEmpty());
            Conf.permanentFactionMemberDenyCommands = Collections.singleton("factions checks top");
            menu().menuUpdate().run();
            assertFalse(menu().execute(16, null));
        } finally {
            Conf.permanentFactionMemberDenyCommands = previous;
        }
    }

    @Test
    void restrictionsProtectDirectChecksOpenHistoryAndReminders() {
        Set<String> previous = Conf.permanentFactionMemberDenyCommands;
        try {
            faction.setPermanent(true);
            dispatch(alice, "checks top");
            assertEquals(MenuType.CHECK_RANKINGS, menu().getType());
            Conf.permanentFactionMemberDenyCommands = Collections.singleton("factions checks top");
            menu().menuUpdate().run();
            assertNull(menu());
            Conf.permanentFactionMemberDenyCommands = Collections.singleton("factions check walls");
            dispatch(alice, "check walls");
            assertTrue(checks.history().isEmpty());
            Conf.permanentFactionMemberDenyCommands = Collections.singleton("f check");
            assertTrue(server.getCommandMap().dispatch(alice, "factions checks"));
            assertNull(menu());
            ticks(22);
            messages(alice);
            advance(Duration.ofMinutes(15));
            ticks(22);
            assertFalse(messages(alice).contains("overdue"));
        } finally {
            Conf.permanentFactionMemberDenyCommands = previous;
        }
    }

    @Test
    void aReloadBetweenPollingAndDeliveryCannotLoseTheOnlyOverdueNotice() {
        ticks(20);
        advance(Duration.ofMinutes(15));
        ticks(20);
        assertFalse(messages(alice).contains("overdue"));
        reload();
        ticks(42);
        assertEquals(1, messages(alice).split("overdue", -1).length - 1);
        assertEquals(1, messages(bob).split("overdue", -1).length - 1);
    }

    @Test
    void onlyAnAcknowledgedBatchSurvivesASaveAndStaleCallbacksCannotConsumeTheRetry() {
        CheckSettings.Rules rules = AtlasConfig.getInstance().getChecks().getWalls();
        long start = GameTime.millis();
        long due = start + rules.getInterval();
        assertNull(checks.poll(CheckType.WALLS, rules, false, start));
        DefenseChecks.Status queued = checks.poll(CheckType.WALLS, rules, false, due);
        assertNotNull(queued);
        assertNotNull(checks.copy().poll(CheckType.WALLS, rules, false, due));
        DefenseChecks.Status retry = checks.poll(CheckType.WALLS, rules, false, due + 1000);
        assertFalse(checks.acknowledge(CheckType.WALLS, queued));
        assertTrue(checks.acknowledge(CheckType.WALLS, retry));
        assertTrue(checks.acknowledge(CheckType.WALLS, retry));
        assertNull(checks.copy().poll(CheckType.WALLS, rules, false, due + 2000));
    }

    @Test
    void aPauseBeforeDeliveryRearmsTheEarlyReminder() {
        ticks(20);
        advance(Duration.ofMinutes(10));
        ticks(20);
        AtlasConfig.getInstance().setGrace(true);
        ticks(22);
        assertFalse(messages(alice).contains("/f check walls"));
        AtlasConfig.getInstance().setGrace(false);
        ticks(42);
        assertEquals(1, messages(alice).split("/f check walls", -1).length - 1);
    }

    @Test
    void quotedCheckToggleCannotReenableConfirmations() {
        set("commands.check", false);
        reload();
        CheckSettings previous = AtlasConfig.getInstance().getChecks();
        set("commands.check", "false");
        reload();
        assertSame(previous, AtlasConfig.getInstance().getChecks());
        dispatch(alice, "check walls");
        assertTrue(checks.history().isEmpty());
    }

    @Test
    void remindersAndOverdueNotificationsFireOncePerCycleAndOnlyForEligibleViewers() {
        bob.addAttachment(plugin, Permission.CHECK.node, false);
        PlayerMock outsider = player("Eve", Permission.CHECK);
        ticks(22);
        messages(alice);
        messages(bob);
        advance(Duration.ofMinutes(10));
        ticks(22);
        assertTrue(messages(alice).contains("/f check walls"));
        assertFalse(messages(bob).contains("/f check walls"));
        assertFalse(messages(outsider).contains("/f check walls"));
        ticks(42);
        assertFalse(messages(alice).contains("/f check walls"));
        advance(Duration.ofMinutes(5));
        ticks(22);
        assertTrue(messages(alice).contains("overdue"));
        ticks(42);
        assertFalse(messages(alice).contains("overdue"));
        assertTrue(checks.history().isEmpty());
        dispatch(alice, "check walls");
        advance(Duration.ofMinutes(10));
        ticks(22);
        String reminders = messages(alice);
        assertTrue(reminders.contains("/f check walls"));
        assertTrue(reminders.contains("/f check buffers"));
    }

    @Test
    void graceAndShieldFreezeTheCountdownAndCannotAwardCredit() {
        dispatch(alice, "check walls");
        advance(Duration.ofMinutes(3));
        AtlasConfig.getInstance().setGrace(true);
        dispatch(alice, "check walls");
        advance(Duration.ofHours(1));
        AtlasConfig.getInstance().setGrace(false);
        CheckSettings.Rules rules = AtlasConfig.getInstance().getChecks().getWalls();
        assertEquals(Duration.ofMinutes(12).toMillis(),
                checks.status(CheckType.WALLS, rules, false, GameTime.millis()).getRemaining());
        faction.setShieldActive(true);
        dispatch(alice, "check walls");
        assertEquals(1, total(alice, "wall-checks"));
        set("wall-checks.pause-during-shield", false);
        reload();
        dispatch(alice, "check walls");
        assertEquals(2, total(alice, "wall-checks"));
        bob.teleport(buffer);
        dispatch(bob, "check buffers");
        assertEquals(0, total(bob, "buffer-checks"));
    }

    @Test
    void historyFiltersByVisibleCurrentMemberAndRespectsItsLimit() {
        set("checks.history-limit", 2);
        reload();
        dispatch(alice, "check walls");
        bob.teleport(buffer);
        dispatch(bob, "check buffers");
        advance(Duration.ofMinutes(1));
        dispatch(alice, "check walls");
        assertEquals(2, checks.history().size());
        assertEquals(2, total(alice, "wall-checks"));
        dispatch(alice, "checks bOb");
        assertTrue(title(0).contains("Bob"));
        assertTrue(lore(0).contains("2025-01-01"));
        assertFalse(title(1).contains("Alice"));
        alice.hidePlayer(plugin, bob);
        menu().menuUpdate().run();
        assertFalse(title(0).contains("Bob"));
        alice.closeInventory();
        dispatch(alice, "checks Bob");
        assertNull(menu());
        alice.showPlayer(plugin, bob);
        member(bob).resetFactionData();
        dispatch(alice, "checks Bob");
        assertNull(menu());
        dispatch(alice, "checks");
        assertTrue(title(0).contains("Alice"));
        assertFalse(title(1).contains("Bob"));
    }

    @Test
    void rankingsUseCombinedCountsAndTheSelectedCalendarPeriod() {
        dispatch(bob, "check walls");
        bob.teleport(buffer);
        dispatch(bob, "check buffers");
        advance(Duration.ofHours(13));
        dispatch(alice, "check walls");
        dispatch(alice, "checks top");
        assertTrue(title(0).contains("Bob"));
        assertTrue(lore(0).contains("Checks 2"), lore(0));
        assertTrue(menu().execute(51, null));
        assertTrue(title(51).contains("Wall checks"));
        assertTrue(title(0).contains("Alice"));
        assertTrue(menu().execute(51, null));
        assertTrue(title(0).contains("Bob"));
        assertTrue(menu().execute(47, null));
        assertTrue(lore(0).contains("Season"));
        assertTrue(menu().execute(47, null));
        assertTrue(lore(0).contains("Today"));
        assertTrue(lore(0).contains("Checks 1"), lore(0));
        assertTrue(lore(1).contains("Checks 0"), lore(1));
    }

    @Test
    void trackingOptOutKeepsTheOperationalLogAndHidesRankings() {
        set("member-stats.enabled", false);
        set("wall-checks.require-location", false);
        reload();
        alice.teleport(buffer);
        dispatch(alice, "check walls");
        assertEquals(1, checks.history().size());
        dispatch(alice, "checks top");
        assertNull(menu());
        set("member-stats.enabled", true);
        reload();
        assertEquals(0, total(alice, "wall-checks"));
        dispatch(alice, "checks");
        assertTrue(title(0).contains("Alice"));
    }

    @Test
    void settingsReloadUpdatesRolesButtonsAndIndependentFeatureSwitches() {
        set("checks.role", "moderator");
        set("buffer-checks.enabled", false);
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.checks.buttons.walls.slot", 3);
        reload();
        dispatch(bob, "check walls");
        assertTrue(checks.history().isEmpty());
        dispatch(alice, "check");
        assertFalse(menu().execute(10, null));
        assertFalse(menu().execute(12, null));
        assertTrue(menu().execute(3, null));
        ticks(2);
        assertEquals(1, checks.history().size());
        set("commands.check", false);
        reload();
        menu().menuUpdate().run();
        assertNull(menu());
        advance(Duration.ofMinutes(2));
        dispatch(alice, "check walls");
        assertEquals(1, checks.history().size());
        dispatch(alice, "checks");
        assertEquals(MenuType.CHECK_HISTORY, menu().getType());
    }

    @Test
    void stockContributionCardsUpgradeFromBothLayoutsAndKeepCustomLore() {
        String path = "dashboard.stats.contributions.lore";
        File file = new File(plugin.getDataFolder(), "menus.yml");
        List<String> beforeChecks = Arrays.asList("&6<period> &8· &aIn &7/ &cOut",
                "&7Money &a<money-in> &7/ &c<money-out>", "&7TNT &a<tnt-in> &7/ &c<tnt-out>",
                "&7XP &a<exp-in> &7/ &c<exp-out>", "", "&7Spawners placed &f<spawners>",
                "&7Mission progress &f<missions>", "&7Raid hits &f<raid-hits>");
        List<String> beforeDuties = new ArrayList<>(beforeChecks);
        beforeDuties.add("&7Walls &f<wall-checks> &8/ &7Buffers &f<buffer-checks>");
        List<String> current = YamlConfiguration.loadConfiguration(file).getStringList(path);
        assertTrue(current.stream().anyMatch(line -> line.contains("<tasks>")));
        for (List<String> stock : Arrays.asList(beforeDuties, beforeChecks)) {
            if (stock == beforeChecks) ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.checks", null);
            ConfigurationTestFiles.set(plugin, "menus.yml", path, stock);
            reload();
            assertEquals(current, YamlConfiguration.loadConfiguration(file).getStringList(path));
            reload();
            assertEquals(current, YamlConfiguration.loadConfiguration(file).getStringList(path));
        }

        List<String> custom = new ArrayList<>(beforeDuties);
        custom.set(0, "Custom <player>");
        ConfigurationTestFiles.set(plugin, "menus.yml", path, custom);
        reload();
        assertEquals(custom, YamlConfiguration.loadConfiguration(file).getStringList(path));
    }

    @Test
    void anUpgradeKeepsStockMetricsRollbackSafeAndPreservesExplicitOptOuts() {
        List<String> previous = Arrays.asList("playtime", "kills", "deaths", "money-in", "money-out",
                "tnt-in", "tnt-out", "exp-in", "exp-out", "spawners", "missions", "raid-hits");
        set("member-stats.metrics", previous);
        set("member-stats.check-tracking", null);
        set("wall-checks", null);
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.checks", null);
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.stats.contributions.lore",
                Collections.singletonList("Custom <player>"));
        reload();
        File file = new File(plugin.getDataFolder(), "factions.yml");
        assertEquals(previous, YamlConfiguration.loadConfiguration(file).getStringList("member-stats.metrics"),
                "Phase 1 rejects unknown enum names at startup");
        dispatch(alice, "check walls");
        assertEquals(1, total(alice, "wall-checks"));
        dispatch(alice, "contributions");
        assertEquals("Custom Alice", lore(0));
        set("member-stats.check-tracking", "none");
        reload();
        alice.closeInventory();
        dispatch(alice, "checks top");
        assertNull(menu());
        assertFalse(AtlasConfig.getInstance().getActivity().getMetrics().contains("wall-checks"));
        assertFalse(AtlasConfig.getInstance().getActivity().tracks(ActivityMetric.WALL_CHECKS));
    }

    @Test
    void aPreviewOwnerWhoRemovedBothCountersKeepsThatChoice() {
        set("member-stats.check-tracking", null);
        reload();
        assertFalse(AtlasConfig.getInstance().getActivity().tracks(ActivityMetric.WALL_CHECKS));
        assertFalse(AtlasConfig.getInstance().getActivity().tracks(ActivityMetric.BUFFER_CHECKS));
        dispatch(alice, "checks top");
        assertNull(menu());
    }

    @Test
    void previewMetricsMoveOutOfTheLegacyListWithoutChangingTheSelectedCounters() {
        set("member-stats.metrics", Arrays.asList("kills", "BUFFER_CHECKS"));
        set("member-stats.check-tracking", null);
        reload();
        File file = new File(plugin.getDataFolder(), "factions.yml");
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(file);
        assertEquals(Collections.singletonList("kills"), saved.getStringList("member-stats.metrics"));
        assertEquals("buffers", saved.getString("member-stats.check-tracking"));
        reload();
        assertTrue(AtlasConfig.getInstance().getActivity().tracks(ActivityMetric.KILLS));
        assertTrue(AtlasConfig.getInstance().getActivity().tracks(ActivityMetric.BUFFER_CHECKS));
        assertFalse(AtlasConfig.getInstance().getActivity().tracks(ActivityMetric.WALL_CHECKS));
    }

    @Test
    void customMetricsStayOptedOutUnlessTheOwnerSelectsChecks() {
        set("member-stats.metrics", Collections.singletonList("money-in"));
        set("member-stats.check-tracking", null);
        set("wall-checks", null);
        reload();
        dispatch(alice, "checks top");
        assertNull(menu());
        set("member-stats.check-tracking", "walls");
        reload();
        dispatch(alice, "check walls");
        alice.teleport(buffer);
        dispatch(alice, "check buffers");
        assertEquals(1, total(alice, "wall-checks"));
        assertEquals(0, total(alice, "buffer-checks"));
        assertEquals(Collections.singletonList("money-in"), AtlasConfig.getInstance().getActivity().getMetrics());
    }

    @Test
    void disabledNoticesAndStaleNotificationsStaySilent() {
        set("wall-checks.reminder-minutes", 0);
        set("wall-checks.notify-overdue", false);
        reload();
        CheckSettings settings = AtlasConfig.getInstance().getChecks();
        long now = GameTime.millis();
        assertNull(checks.poll(CheckType.WALLS, settings.getWalls(), false, now));
        assertNull(checks.poll(CheckType.WALLS, settings.getWalls(), false, now + Duration.ofMinutes(14).toMillis()));
        assertNull(checks.poll(CheckType.WALLS, settings.getWalls(), false, now + Duration.ofMinutes(16).toMillis()));
        assertNull(checks.poll(CheckType.BUFFERS, settings.getBuffers(), false, now));
        advance(Duration.ofMinutes(26));
        DefenseChecks.Status notice = checks.poll(CheckType.BUFFERS, settings.getBuffers(), false, GameTime.millis());
        assertEquals(Duration.ofMinutes(4).toMillis(), notice.getRemaining());
        assertTrue(checks.isCurrent(CheckType.BUFFERS, notice));
        bob.teleport(buffer);
        dispatch(bob, "check buffers");
        assertFalse(checks.isCurrent(CheckType.BUFFERS, notice));
    }

    @Test
    void historyPagesClampAfterMembershipChangesAndNeverRevealHiddenAlts() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.stats.rows", 2);
        reload();
        for (int i = 0; i < 10; i++) {
            dispatch(i == 0 ? alice : bob, "check walls");
            advance(Duration.ofMinutes(1));
        }
        dispatch(alice, "checks");
        assertTrue(title(0).contains("Bob"));
        assertTrue(menu().execute(17, null));
        assertTrue(title(0).contains("Alice"));
        member(bob).setAlt(true);
        menu().menuUpdate().run();
        assertFalse(menu().execute(9, null));
        assertFalse(menu().execute(17, null));
        assertTrue(title(0).contains("Alice"));
        assertFalse(title(1).contains("Bob"));
    }

    @Test
    void historyAndRankingsEnforceTheirOwnRolesOnReload() {
        bob.addAttachment(plugin, Permission.CHECKS.node, true);
        bob.addAttachment(plugin, Permission.CHECKS_TOP.node, true);
        dispatch(bob, "checks");
        assertEquals(MenuType.CHECK_HISTORY, Menu.getMenu(bob).getType());
        set("checks.history-role", "leader");
        set("checks.rankings-role", "leader");
        reload();
        Menu.getMenu(bob).menuUpdate().run();
        assertNull(Menu.getMenu(bob));
        dispatch(bob, "checks top");
        assertNull(Menu.getMenu(bob));
        dispatch(bob, "check");
        assertFalse(Menu.getMenu(bob).execute(14, null));
        assertFalse(Menu.getMenu(bob).execute(16, null));
    }

    @Test
    void invalidTimingDoesNotPartiallyReplaceTheLiveConfiguration() {
        CheckSettings previous = AtlasConfig.getInstance().getChecks();
        set("wall-checks.interval-minutes", 0);
        set("commands.check", false);
        reload();
        assertSame(previous, AtlasConfig.getInstance().getChecks());
        dispatch(alice, "check walls");
        assertEquals(1, checks.history().size());
    }

    private long total(PlayerMock player, String key) {
        return MemberActivity.snapshot(member(player), ActivityPeriod.SEASON, GameTime.millis())
                .getOrDefault(key, BigDecimal.ZERO).longValueExact();
    }

    private void set(String path, Object value) {
        ConfigurationTestFiles.set(plugin, "factions.yml", path, value);
    }

    private void reload() {
        AtlasConfig.getInstance().reload();
    }

    private Menu menu() {
        return Menu.getMenu(alice);
    }

    private String title(int slot) {
        return ChatColor.stripColor(menu().getInventory().getItem(slot).getItemMeta().getDisplayName());
    }

    private String lore(int slot) {
        return ChatColor.stripColor(String.join(" ", menu().getInventory().getItem(slot).getItemMeta().getLore()));
    }
}
