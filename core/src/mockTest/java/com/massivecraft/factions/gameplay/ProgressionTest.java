package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.event.FactionUpgradeEvent;
import com.massivecraft.factions.integration.placeholders.ClipPlaceholderAPIManager;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.menu.menus.FactionUpgradeMenu;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionProgress;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.missions.listeners.MissionBukkitListener;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import net.kyori.adventure.text.Component;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressionTest extends GameplayTest {

    private PlayerMock alice;
    private PlayerMock bob;
    private MemoryFaction faction;
    private FactionProgress progress;

    @BeforeEach
    void setUp() {
        alice = player("Alice", Permission.CREATE, Permission.MENU, Permission.LEVELS, Permission.QUESTS,
                Permission.CHECK_WALLS, Permission.HELP);
        faction = (MemoryFaction) create(alice, "Ember");
        bob = player("Bob", Permission.MENU, Permission.LEVELS, Permission.QUESTS, Permission.CHECK_WALLS);
        member(bob).setFaction(faction, false);
        member(bob).setRole(Role.NORMAL);
        progress = faction.getProgress();
    }

    private void set(String key, Object value) {
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression." + key, value);
    }

    private ProgressionSettings rules() {
        return AtlasConfig.getInstance().getFaction().getProgression();
    }

    private void enable() {
        set("enabled", true);
        AtlasConfig.getInstance().reload();
        assertTrue(rules().enabled());
    }

    private FactionProgress.View view(PlayerMock player) {
        return progress.view(rules(), member(player).getId(), GameTime.millis());
    }

    private void record(PlayerMock player, ProgressSource source, int count) {
        Progression.record(faction, member(player), source, count);
    }

    private String lore(PlayerMock player, int slot) {
        return ChatColor.stripColor(Menu.getMenu(player).getInventory().getItem(slot).getItemMeta().getLore().toString());
    }

    @Test
    void disabledByDefaultAndDashboardChecksRolesPermissionsAndAltsAgainOnClick() {
        record(alice, ProgressSource.MISSIONS, 100);
        assertTrue(progress.isEmpty());
        dispatch(alice, "quests");
        assertNull(Menu.getMenu(alice));
        dispatch(alice, "menu");
        assertFalse(Menu.getMenu(alice).execute(13, null));
        assertFalse(Menu.getMenu(alice).execute(19, null));
        set("quest-role", "moderator");
        enable();
        dispatch(bob, "menu");
        Menu dashboard = Menu.getMenu(bob);
        assertFalse(dashboard.execute(19, null));
        assertTrue(dashboard.execute(13, null));
        bob.addAttachment(plugin, Permission.LEVELS.node, false);
        ticks(2);
        assertSame(dashboard, Menu.getMenu(bob));
        assertFalse(dashboard.execute(13, null));
        member(bob).setRole(Role.MODERATOR);
        dashboard.menuUpdate().run();
        assertTrue(dashboard.execute(19, null));
        member(bob).setAlt(true);
        ticks(2);
        assertSame(dashboard, Menu.getMenu(bob));
        dispatch(bob, "quest");
        assertSame(dashboard, Menu.getMenu(bob));
    }

    @Test
    void disabledCommandsStayOutOfAutomaticHelpAndSuggestionsAcrossReloads() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "help-settings.auto", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "help-settings.entries", 500);
        AtlasConfig.getInstance().reload();
        dispatch(alice, "help");
        String help = messages(alice);
        assertTrue(help.contains("/f menu"), help);
        assertFalse(help.contains("/f quests"));
        assertFalse(help.contains("/f levels"));
        assertFalse(suggestions().contains("level"));
        assertFalse(suggestions().contains("quests"));
        set("quests-enabled", false);
        enable();
        dispatch(alice, "help");
        help = messages(alice);
        assertTrue(help.contains("/f levels"), help);
        assertFalse(help.contains("/f quests"));
        assertTrue(suggestions().contains("level"));
        assertFalse(suggestions().contains("quest"));
    }

    private List<String> suggestions() {
        return plugin.getBaseCommand().onTabComplete(alice, plugin.getCommand("factions"), "f", new String[]{""});
    }

    @Test
    void levelOnlyServersCanReplaceTheSourceListWithoutEditingDisabledQuests() {
        set("sources", List.of(Map.of("source", "spawners", "xp", 10, "daily-limit", 1, "cooldown-seconds", 0)));
        set("quests-enabled", false);
        set("include-alts", true);
        enable();
        member(bob).setAlt(true);
        record(bob, ProgressSource.FISH, 10);
        assertTrue(progress.isEmpty());
        record(bob, ProgressSource.SPAWNERS, 2);
        assertEquals(10, view(bob).getXp());
        assertEquals(10, view(bob).getPersonalXp());
    }

    @Test
    void onlyAcceptedChecksAdvanceSharedGoalsAndBonusXpIsNotPersonal() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "wall-checks.require-location", false);
        ConfigurationTestFiles.set(plugin, "factions.yml", "member-stats.enabled", false);
        enable();
        dispatch(alice, "check walls");
        dispatch(alice, "check walls");
        advance(Duration.ofMinutes(1));
        dispatch(alice, "check walls");
        assertEquals(1, view(alice).getObjectives().get(0).getProgress());
        advance(Duration.ofMinutes(2));
        dispatch(bob, "check walls");
        advance(Duration.ofMinutes(2));
        dispatch(alice, "check walls");
        ticks(2);
        assertEquals(40, view(alice).getXp());
        assertEquals(10, view(alice).getPersonalXp());
        assertEquals(2, view(alice).getObjectives().get(0).getPersonal());
        assertEquals(1, view(bob).getObjectives().get(0).getPersonal());
        assertEquals(2, faction.getPoints());
        assertTrue(messages(alice).contains("Wall watch"));
        ClipPlaceholderAPIManager placeholders = new ClipPlaceholderAPIManager();
        assertEquals("40", placeholders.onRequest(alice, "faction_xp"));
        assertEquals("60", placeholders.onRequest(alice, "faction_xp_remaining"));
        assertEquals("5", placeholders.onRequest(bob, "player_faction_xp"));
        assertEquals("1", placeholders.onRequest(bob, "faction_quests_completed"));
        assertEquals("4", placeholders.onRequest(bob, "faction_quests_total"));
        dispatch(bob, "menu");
        assertTrue(Menu.getMenu(bob).execute(19, null));
        ticks(2);
        assertEquals(MenuType.QUESTS, Menu.getMenu(bob).getType());
        assertTrue(lore(bob, 0).contains("Your contribution 1"));
        assertTrue(lore(bob, 0).contains("3/3"));
        assertTrue(lore(bob, 3).contains("Locked"));
        assertTrue(Menu.getMenu(bob).execute(49, null));
        ticks(2);
        assertTrue(Menu.getMenu(bob).execute(13, null));
        ticks(2);
        assertEquals(MenuType.LEVELS, Menu.getMenu(bob).getType());
        assertTrue(lore(bob, 0).contains("Total XP 40"));
        assertTrue(lore(bob, 1).contains("Required XP 100"));
        advance(Duration.ofMinutes(5));
        dispatch(bob, "check walls");
        assertEquals(45, view(alice).getXp());
        assertEquals(2, faction.getPoints());
    }

    @Test
    void customTiersPageWithoutRankingControlsAndAwardsCannotWrapThePointsBalance() {
        List<Map<String, Object>> levels = new ArrayList<>();
        for (int i = 1; i <= 10; i++) levels.add(Map.of("name", "Rank " + i, "xp", i * 5, "points", 3));
        set("levels", levels);
        set("announcements", false);
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.stats.rows", 2);
        enable();
        faction.addPoints(Integer.MAX_VALUE - 1);
        messages(alice);
        record(alice, ProgressSource.MISSIONS, 50);
        ticks(2);
        assertFalse(messages(alice).contains("Rank "));
        assertEquals(Integer.MAX_VALUE, faction.getPoints());
        dispatch(alice, "level");
        Menu menu = Menu.getMenu(alice);
        assertTrue(lore(alice, 0).contains("Maximum level"));
        assertFalse(menu.execute(11, null));
        assertFalse(menu.execute(15, null));
        assertTrue(menu.execute(17, null));
        assertTrue(lore(alice, 1).contains("Required XP 50"));
        assertTrue(lore(alice, 1).contains("Unlocked"));
        assertTrue(menu.execute(9, null));
        assertTrue(lore(alice, 0).contains("Total XP 50"));
    }

    @Test
    void finalMissionUnitCannotUnlockAndAdvanceMissionCrewInOneAction() {
        enable();
        record(alice, ProgressSource.MISSIONS, 49);
        record(bob, ProgressSource.MISSIONS, 50);
        assertEquals(99, view(alice).getXp());
        startMission(MissionType.EXP_GAINED, List.of());
        assertTrue(MissionProgress.contribute(alice, MissionType.EXP_GAINED, 1));
        assertEquals(120, view(alice).getXp());
        assertEquals(0, view(alice).getObjectives().get(3).getProgress());
        startMission(MissionType.EXP_GAINED, List.of());
        assertTrue(MissionProgress.contribute(bob, MissionType.EXP_GAINED, 1));
        assertEquals(1, view(bob).getObjectives().get(3).getPersonal());
    }

    private void startMission(MissionType type, List<String> commands) {
        faction.setMissionType(type);
        faction.setMissionStatus(new Mission(type, 1, commands, "one"));
    }

    @Test
    void pausedMissionsKeepProgressAndLeaveIndependentQuestCreditEnabled() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.missions", false);
        enable();
        startMission(MissionType.FISH, List.of());
        Mission mission = faction.getMissionStatus();
        new MissionBukkitListener().onFishEvent(new PlayerFishEvent(alice, alice,
                new FishHookMock(server, UUID.randomUUID()), PlayerFishEvent.State.CAUGHT_FISH));
        assertSame(mission, faction.getMissionStatus());
        assertEquals(0, mission.getCurrentStatus());
        assertEquals(2, view(alice).getXp());
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.missions", true);
        AtlasConfig.getInstance().reload();
        assertTrue(MissionProgress.contribute(alice, MissionType.FISH, 1));
        assertNull(faction.getMissionStatus());
    }

    @Test
    void catchAndMissionShareEligibilityEvenWhenTheCatchAloneUnlocksTheQuest() {
        set("levels", List.of(Map.of("name", "Fishers", "xp", 2, "points", 0)));
        enable();
        startMission(MissionType.FISH, List.of());
        new MissionBukkitListener().onFishEvent(new PlayerFishEvent(alice, alice,
                new FishHookMock(server, UUID.randomUUID()), PlayerFishEvent.State.CAUGHT_FISH));
        assertEquals(23, view(alice).getXp());
        assertEquals(1, view(alice).getObjectives().get(1).getProgress());
        assertEquals(0, view(alice).getObjectives().get(3).getProgress());
    }

    @Test
    void spawnerPlacementOnlyCountsInOwnLandAndSharesTheMissionUnlockBoundary() {
        set("sources", List.of(
                Map.of("source", "spawners", "xp", 100, "daily-limit", 10, "cooldown-seconds", 0),
                Map.of("source", "mission-completions", "xp", 20, "daily-limit", 3, "cooldown-seconds", 0)));
        set("quests", List.of(Map.of("id", "crew", "name", "Crew", "period", "weekly",
                "source", "mission-completions", "target", 1, "minimum-level", 1, "points", 10, "xp", 50)));
        enable();
        Block block = alice.getLocation().getBlock();
        block.setType(Material.SPAWNER);
        ItemStack spawner = new ItemStack(Material.SPAWNER);
        BlockPlaceEvent event = new BlockPlaceEvent(block, block.getState(), block, spawner, alice, true, EquipmentSlot.HAND);
        MissionBukkitListener listener = new MissionBukkitListener();
        listener.onBlockPlacement(event);
        assertTrue(progress.isEmpty());
        Board.getInstance().setFactionAt(faction, new FLocation(block.getLocation()));
        faction.setMissionType(MissionType.BLOCK_PLACE);
        faction.setMissionStatus(new Mission(MissionType.BLOCK_PLACE, 1, spawner, List.of(), "place"));
        listener.onBlockPlacement(event);
        assertEquals(120, view(alice).getXp());
        assertEquals(0, view(alice).getObjectives().get(0).getProgress());
    }

    @Test
    void enemyKillSharesMissionEligibilityAndIndirectKillsStillCountOnlyOnce() {
        PlayerMock enemy = player("Eve", Permission.CREATE);
        faction.setRelationWish(create(enemy, "Frost"), Relation.ENEMY);
        set("levels", List.of(Map.of("name", "First", "xp", 10, "points", 5)));
        enable();
        MissionBukkitListener listener = new MissionBukkitListener();
        PlayerDeathEvent death = new PlayerDeathEvent(enemy, DamageSource.builder(DamageType.GENERIC).build(),
                new ArrayList<>(), 0, Component.empty());
        enemy.setKiller(alice);
        faction.setMissionType(MissionType.ENTITY_KILL);
        faction.setMissionStatus(new Mission(MissionType.ENTITY_KILL, 1, EntityType.PLAYER, List.of(), "kill"));
        advance(Duration.ofSeconds(Conf.noPVPDamageToOthersForXSecondsAfterLogin + 1L));
        assertFalse(enemy.simulateDamage(3, alice).isCancelled());
        listener.onEntityKill(death);
        assertEquals(31, view(alice).getXp());
        assertEquals(0, view(alice).getObjectives().get(3).getProgress());
        advance(Duration.ofHours(1));
        assertFalse(enemy.simulateDamage(1, DamageSource.builder(DamageType.FALL).build()).isCancelled());
        enemy.setKiller(alice);
        listener.onEntityKill(death);
        listener.onEntityKill(death);
        assertEquals(41, view(alice).getXp());
    }

    @Test
    void levelAndConsoleMissionRewardCannotWrapAndAnnounceOnlyCreditedPoints() {
        set("levels", List.of(Map.of("name", "First", "xp", 1, "points", 5)));
        enable();
        faction.setPoints(Integer.MAX_VALUE - 1);
        startMission(MissionType.EXP_GAINED, List.of("f points give <faction> 1"));
        assertTrue(MissionProgress.contribute(alice, MissionType.EXP_GAINED, 1));
        ticks(2);
        assertEquals(Integer.MAX_VALUE, faction.getPoints());
        String feedback = messages(alice);
        assertTrue(feedback.contains("earned 1 points"), feedback);
    }

    @Test
    void pointUpgradeRechecksBalanceAfterAnotherSpendDuringTheEvent() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "upgrade-settings.vault", false);
        enable();
        faction.setPoints(100);
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void spend(FactionUpgradeEvent event) {
                faction.subtractPoints(10);
            }
        }, plugin);
        assertTrue(new FactionUpgradeMenu(alice).execute(10, null));
        assertEquals(90, faction.getPoints());
        assertEquals(0, faction.getUpgrade(UpgradeType.CROPS).getLevel());
    }

    @Test
    void twoOpenUpgradeMenusCannotChargeTwiceForTheSameTier() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "upgrade-settings.vault", false);
        enable();
        faction.setPoints(200);
        FactionUpgradeMenu first = new FactionUpgradeMenu(alice);
        FactionUpgradeMenu second = new FactionUpgradeMenu(bob);
        assertTrue(first.execute(10, null));
        assertTrue(second.execute(10, null));
        assertEquals(100, faction.getPoints());
        assertEquals(1, faction.getUpgrade(UpgradeType.CROPS).getLevel());
    }

    @Test
    void concurrentPointCreditsAndDebitsPreserveEveryChange() throws Exception {
        faction.setPoints(500000);
        ExecutorService workers = Executors.newFixedThreadPool(4);
        try {
            List<Callable<Void>> changes = new ArrayList<>();
            for (int worker = 0; worker < 4; worker++) {
                changes.add(() -> {
                    for (int i = 0; i < 25000; i++) {
                        faction.addPoints(5);
                        faction.subtractPoints(3);
                    }
                    return null;
                });
            }
            for (Future<Void> change : workers.invokeAll(changes)) change.get();
            assertEquals(700000, faction.getPoints());
        } finally {
            workers.shutdownNow();
        }
    }

    @Test
    void questOnlyModeSkipsUnusedSourcesAndDoesNotStartANewSeasonOrVictimCooldown() {
        PlayerMock enemy = player("Eve", Permission.CREATE);
        faction.setRelationWish(create(enemy, "Frost"), Relation.ENEMY);
        enable();
        record(alice, ProgressSource.MISSIONS, 3);
        set("season", "new");
        set("levels-enabled", false);
        AtlasConfig.getInstance().reload();
        Progression.enemyKill(member(alice), member(enemy));
        set("season", "default");
        set("levels-enabled", true);
        AtlasConfig.getInstance().reload();
        assertEquals(3, view(alice).getXp());
        set("levels-enabled", false);
        AtlasConfig.getInstance().reload();
        Progression.enemyKill(member(alice), member(enemy));
        record(alice, ProgressSource.MISSION_COMPLETIONS, 1);
        set("levels-enabled", true);
        AtlasConfig.getInstance().reload();
        Progression.enemyKill(member(alice), member(enemy));
        record(alice, ProgressSource.MISSION_COMPLETIONS, 1);
        assertEquals(33, view(alice).getXp());
    }

    @Test
    void questEditsApplyAfterResetAndPreserveTheStartedTargetAndPayout() {
        enable();
        record(alice, ProgressSource.FISH, 8);
        editCatch(8, 30, 3);
        assertEquals(10, view(alice).getObjectives().get(0).getTarget());
        record(bob, ProgressSource.FISH, 2);
        assertEquals(40, view(alice).getXp());
        assertEquals(2, faction.getPoints());
        editCatch(15, 40, 4);
        dispatch(alice, "quests");
        assertTrue(lore(alice, 0).contains("10/10"));
        FactionProgress.Objective completed = view(alice).getObjectives().get(0);
        assertTrue(completed.isComplete());
        assertEquals(20, completed.getRewardXp());
        assertEquals(2, completed.getRewardPoints());
        record(bob, ProgressSource.FISH, 5);
        assertEquals(2, faction.getPoints());
        advance(Duration.ofDays(1));
        assertEquals(15, view(alice).getObjectives().get(0).getTarget());
        record(alice, ProgressSource.FISH, 15);
        assertEquals(45, view(alice).getObjectives().get(0).getRewardXp());
        assertEquals(115, view(alice).getXp());
        assertEquals(11, faction.getPoints()); // Two quest payouts (2 + 4) and the level-one bonus (5).
    }

    private void editCatch(int target, int xp, int points) {
        set("quests", List.of(Map.of("id", "catch", "name", "Fresh catch", "period", "daily",
                "source", "fish", "target", target, "minimum-level", 0, "points", points, "xp", xp)));
        AtlasConfig.getInstance().reload();
    }

    @Test
    void missionOverfillAndReentryPayOnceAndOnlyLaterContributionsCountForUnlockedQuests() {
        set("levels", List.of(Map.of("name", "First", "xp", 15, "points", 3),
                Map.of("name", "Second", "xp", 30, "points", 4)));
        enable();
        Mission mission = new Mission(MissionType.EXP_GAINED, 10, List.of(), "xp");
        faction.setMissionType(mission.getType());
        faction.setMissionStatus(mission);
        assertTrue(MissionProgress.contribute(alice, mission.getType(), 100));
        assertFalse(MissionProgress.contribute(alice, mission.getType(), 1));
        assertEquals(30, view(alice).getXp());
        assertEquals(2, view(alice).getLevel());
        assertEquals(0, view(alice).getNextLevelXp());
        assertEquals(7, faction.getPoints());
        assertEquals(0, view(alice).getObjectives().get(3).getProgress());
        assertFalse(view(alice).getObjectives().get(3).isLocked());
        record(bob, ProgressSource.MISSION_COMPLETIONS, 1);
        assertEquals(1, view(bob).getObjectives().get(3).getPersonal());
        set("levels", List.of(Map.of("name", "First", "xp", 60, "points", 3),
                Map.of("name", "Second", "xp", 75, "points", 4)));
        AtlasConfig.getInstance().reload();
        record(alice, ProgressSource.MISSIONS, Integer.MAX_VALUE);
        assertEquals(90, view(alice).getXp());
        assertEquals(7, faction.getPoints());
        assertEquals("2", new ClipPlaceholderAPIManager().onRequest(alice, "faction_level"));
    }

    @Test
    void seasonChangesResetOnFirstCreditAndDisablingEitherFeaturePreservesStoredProgress() {
        set("quests-enabled", false);
        enable();
        record(alice, ProgressSource.MISSIONS, 100);
        record(alice, ProgressSource.MISSIONS, 1);
        assertEquals(50, view(alice).getXp());
        assertTrue(view(alice).getObjectives().isEmpty());
        set("quests-enabled", true);
        set("levels-enabled", false);
        AtlasConfig.getInstance().reload();
        record(alice, ProgressSource.FISH, 10);
        assertEquals(0, view(alice).getXp());
        assertTrue(view(alice).getObjectives().get(1).isComplete());
        assertEquals(2, faction.getPoints());
        set("levels-enabled", true);
        AtlasConfig.getInstance().reload();
        assertEquals(50, view(alice).getXp());
        set("season", "spring");
        AtlasConfig.getInstance().reload();
        assertEquals(0, view(alice).getXp());
        assertEquals(0, view(alice).getObjectives().get(1).getProgress());
        record(alice, ProgressSource.MISSIONS, 3);
        assertEquals(3, view(alice).getXp());
        assertEquals(2, faction.getPoints());
    }

    @Test
    void factionWideEnemyCooldownSurvivesMemberChangesAndSkipsBypassAltsAndNonEnemies() {
        PlayerMock enemy = player("Eve", Permission.CREATE);
        Faction other = create(enemy, "Frost");
        enable();
        faction.setRelationWish(other, Relation.ALLY);
        other.setRelationWish(faction, Relation.ALLY);
        assertEquals(Relation.ALLY, faction.getRelationTo(other));
        Progression.enemyKill(member(alice), member(bob));
        Progression.enemyKill(member(alice), member(enemy));
        faction.setRelationWish(other, Relation.ENEMY);
        assertEquals(Relation.ENEMY, faction.getRelationTo(other));
        member(enemy).setAlt(true);
        Progression.enemyKill(member(alice), member(enemy));
        member(enemy).setAlt(false);
        member(bob).setIsAdminBypassing(true);
        record(bob, ProgressSource.FISH, 5);
        member(bob).setIsAdminBypassing(false);
        member(bob).setAlt(true);
        record(bob, ProgressSource.MISSIONS, 5);
        member(bob).setAlt(false);
        plugin.setLocked(true);
        record(alice, ProgressSource.MISSIONS, 5);
        plugin.setLocked(false);
        record(enemy, ProgressSource.MISSIONS, 10);
        assertTrue(progress.isEmpty());
        Progression.enemyKill(member(alice), member(enemy));
        member(alice).setFaction(other, false);
        advance(Duration.ofMinutes(59));
        Progression.enemyKill(member(bob), member(enemy));
        assertEquals(10, view(bob).getXp());
        advance(Duration.ofMinutes(1));
        Progression.enemyKill(member(bob), member(enemy));
        assertEquals(20, view(bob).getXp());
    }

    @Test
    void localMidnightAndMondayResetsRespectDstCooldownAndMissedStreaks() {
        set("time-zone", "America/New_York");
        set("streak-bonus-limit", 1);
        enable();
        long saturday = Instant.parse("2025-03-09T04:59:59Z").toEpochMilli();
        long sunday = saturday + 1000;
        long monday = sunday + Duration.ofHours(23).toMillis();
        String id = member(alice).getId();
        ProgressionSettings settings = rules();
        progress.contribute(settings, ProgressSource.FISH, id, 30, null, saturday);
        progress.contribute(settings, ProgressSource.BUFFER_CHECKS, id, 12, null, saturday);
        assertEquals(130, progress.view(settings, id, saturday).getXp());
        assertNull(progress.contribute(settings, ProgressSource.FISH, id, 10, null, sunday));
        FactionProgress.View fresh = progress.view(settings, id, sunday);
        assertEquals(monday, fresh.getObjectives().get(1).getResetsAt());
        assertEquals(0, fresh.getObjectives().get(1).getProgress());
        assertEquals(12, fresh.getObjectives().get(2).getProgress());
        assertEquals(25, fresh.getObjectives().get(1).getRewardXp());
        progress.contribute(settings, ProgressSource.FISH, id, 10, null, sunday + 5000);
        progress.contribute(settings, ProgressSource.BUFFER_CHECKS, id, 3, null, sunday + 300000);
        assertTrue(progress.view(settings, id, monday - 1).getObjectives().get(2).isComplete());
        assertEquals(0, progress.view(settings, id, monday).getObjectives().get(2).getProgress());
        assertEquals(1, progress.view(settings, id, monday).getObjectives().get(2).getStreak());
        FactionProgress.Award award = progress.contribute(settings, ProgressSource.FISH, id, 10, null, monday);
        assertEquals(3, award.getCompleted().get(0).getStreak());
        assertEquals(25, award.getCompleted().get(0).getRewardXp());
        assertEquals(0, progress.view(settings, id, monday + Duration.ofDays(2).toMillis())
                .getObjectives().get(1).getStreak());
        assertTrue(progress.isValid());
    }

    @Test
    void concurrentCreditsRespectTheDailyCapAndCannotPayTheSameQuestOrTierTwice() throws Exception {
        set("quests", List.of(Map.of("id", "work", "name", "Work", "period", "weekly", "source", "missions",
                "target", 15, "minimum-level", 0, "points", 3, "xp", 50)));
        enable();
        ProgressionSettings settings = rules();
        long now = GameTime.millis();
        String id = member(alice).getId();
        ExecutorService workers = Executors.newFixedThreadPool(4);
        try {
            List<Callable<FactionProgress.Award>> calls = new ArrayList<>();
            for (int i = 0; i < 100; i++) {
                calls.add(() -> progress.contribute(settings, ProgressSource.MISSIONS, id, 1, null, now));
            }
            int points = 0;
            for (Future<FactionProgress.Award> call : workers.invokeAll(calls)) {
                FactionProgress.Award result = call.get();
                if (result != null) points += result.getPoints();
            }
            assertEquals(8, points);
            assertEquals(100, view(alice).getXp());
            assertEquals(50, view(alice).getPersonalXp());
            assertEquals(15, view(alice).getObjectives().get(0).getPersonal());
        } finally {
            workers.shutdownNow();
        }
    }

    @Test
    void malformedReloadKeepsWorkingRulesAndOwnerDefinedLists() {
        enable();
        ProgressionSettings previous = rules();
        set("levels", List.of(Map.of("name", "First", "xp", 100, "points", 3),
                Map.of("name", "Second", "xp", 100, "points", 5)));
        AtlasConfig.getInstance().reload();
        assertSame(previous, rules());
        set("levels", List.of(Map.of("name", "Only", "xp", 25, "points", 7)));
        AtlasConfig.getInstance().reload();
        assertEquals(1, rules().getLevels().size());
        previous = rules();
        set("include-alts", "yes");
        AtlasConfig.getInstance().reload();
        assertSame(previous, rules());
        record(alice, ProgressSource.MISSIONS, 25);
        assertEquals(7, faction.getPoints());
    }
}
