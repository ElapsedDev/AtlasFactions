package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.config.settings.RewardSettings.Effect;
import com.massivecraft.factions.integration.placeholders.ClipPlaceholderAPIManager;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.menu.menus.FactionShop;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.progression.AchievementHistory;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.progression.PerkSelection;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.util.WarmUpUtil;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactionRewardsTest extends GameplayTest {

    private PlayerMock leader;
    private PlayerMock recruit;
    private MemoryFaction faction;
    private FactionProgress progress;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE, Permission.MENU, Permission.ACHIEVEMENTS, Permission.PERKS,
                Permission.PERKS_MANAGE, Permission.SHOW, Permission.SHOP);
        faction = (MemoryFaction) create(leader, "Ember");
        recruit = player("River", Permission.ACHIEVEMENTS, Permission.PERKS, Permission.PERKS_MANAGE);
        member(recruit).setFaction(faction, false);
        member(recruit).setRole(Role.RECRUIT);
        progress = faction.getProgress();
    }

    private void set(String path, Object value) {
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression." + path, value);
    }

    private void enable() {
        set("enabled", true);
        set("achievements.enabled", true);
        set("perks.enabled", true);
        AtlasConfig.getInstance().reload();
        assertTrue(rules().getRewards().isAchievementsEnabled());
        assertTrue(rules().getRewards().isPerksEnabled());
    }

    private ProgressionSettings rules() {
        return AtlasConfig.getInstance().getFaction().getProgression();
    }

    private FactionProgress.View view() {
        return progress.view(rules(), member(leader).getId(), GameTime.millis());
    }

    private void record(PlayerMock player, ProgressSource source, int units) {
        Progression.record(faction, member(player), source, units);
    }

    @Test
    void optInMenusFilterHiddenTiersAndRecheckTheManagerOnDelayedClicks() {
        set("enabled", true);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "perks");
        dispatch(leader, "achievements");
        assertNull(Menu.getMenu(leader));
        dispatch(leader, "menu");
        assertFalse(Menu.getMenu(leader).execute(18, null));
        assertFalse(Menu.getMenu(leader).execute(25, null));
        enable();
        record(leader, ProgressSource.WALL_CHECKS, 10);
        record(leader, ProgressSource.MISSIONS, 10);
        ClipPlaceholderAPIManager api = new ClipPlaceholderAPIManager();
        assertEquals("9", api.onRequest(leader, "faction_achievements_total"));
        assertEquals("1", api.onRequest(leader, "faction_achievements_completed"));
        dispatch(leader, "menu");
        assertTrue(Menu.getMenu(leader).execute(18, null));
        ticks(2);
        assertEquals(MenuType.ACHIEVEMENTS, Menu.getMenu(leader).getType());
        dispatch(leader, "achievements completed");
        assertTrue(title(0).contains("Bronze"));
        assertFalse(title(1).contains("Silver"));
        dispatch(leader, "achievement progress");
        assertTrue(title(0).contains("Silver"));
        dispatch(leader, "menu");
        assertTrue(Menu.getMenu(leader).execute(25, null));
        ticks(2);
        Menu menu = Menu.getMenu(leader);
        assertEquals(MenuType.PERKS, menu.getType());
        assertTrue(menu.execute(0, null));
        leader.addAttachment(plugin, Permission.PERKS_MANAGE.node, false);
        ticks(2);
        assertEquals(0, progress.bonus(rules(), Effect.CHECK_XP));
        assertFalse(menu.execute(0, null));
        dispatch(recruit, "perks activate watchtower");
        assertEquals(0, progress.bonus(rules(), Effect.CHECK_XP));
        leader.addAttachment(plugin, Permission.PERKS_MANAGE.node, true);
        menu.menuUpdate().run();
        assertTrue(menu.execute(0, null));
        ticks(2);
        assertEquals(20, progress.bonus(rules(), Effect.CHECK_XP));
        assertEquals("1", api.onRequest(leader, "faction_perks_active"));
        assertEquals("1", api.onRequest(leader, "faction_perks_slots"));
        dispatch(leader, "perk active");
        assertTrue(title(0).contains("Watchtower"));
        assertFalse(title(1).contains("Siege"));
    }

    private String title(int slot) {
        return Menu.getMenu(leader).getInventory().getItem(slot).getItemMeta().getDisplayName();
    }

    @Test
    void emptyRewardFiltersPointToTheUnfilteredMenus() {
        enable();
        dispatch(leader, "perks active");
        Menu menu = Menu.getMenu(leader);
        int center = (menu.getInventory().getSize() - 9) / 2;
        assertTrue(title(center).contains("No active perks"), title(center));
        assertTrue(perkLore(menu, center).contains("/f perks"));
        assertFalse(menu.execute(center, null));

        dispatch(leader, "achievements completed");
        assertTrue(title(center).contains("No matching achievements"), title(center));
        dispatch(leader, "achievements");
        assertTrue(title(0).contains("Bronze"));
    }

    @Test
    void unlockedPerksExplainViewOnlyAccessAndRespectPermissionChanges() {
        set("perks.slots", List.of(1));
        set("perks.entries", List.of(Map.of("id", "watch", "name", "Watch", "category", "Defense",
                "minimum-level", 0, "effect", "check-xp", "bonus", 20)));
        enable();
        dispatch(recruit, "perks");
        assertBlocked(Menu.getMenu(recruit), 0, "View only");

        leader.addAttachment(plugin, Permission.PERKS_MANAGE.node, false);
        dispatch(leader, "perks");
        Menu menu = Menu.getMenu(leader);
        assertBlocked(menu, 0, "View only");
        leader.addAttachment(plugin, Permission.PERKS_MANAGE.node, true);
        menu.menuUpdate().run();
        assertTrue(perkLore(menu, 0).contains("Click to activate"));
        assertFalse(perkLore(menu, 0).contains("View only"));
    }

    @Test
    void cooldownRaidAndSeasonApplyToCommandsAndOnlyAcceptedActionsGetBoosted() {
        enable();
        dispatch(leader, "perks activate watchtower");
        assertTrue(progress.isEmpty());
        record(leader, ProgressSource.WALL_CHECKS, 10);
        record(leader, ProgressSource.MISSIONS, 10);
        faction.setCurrentlyRaiding(true);
        dispatch(leader, "perks activate watchtower");
        assertEquals(0, progress.bonus(rules(), Effect.CHECK_XP));
        faction.setCurrentlyRaiding(false);
        dispatch(leader, "perks activate watchtower");
        dispatch(leader, "perks reset");
        assertEquals(20, progress.bonus(rules(), Effect.CHECK_XP));
        long xp = view().getXp();
        record(leader, ProgressSource.WALL_CHECKS, 10);
        assertEquals(xp, view().getXp());
        advance(Duration.ofMinutes(5));
        record(leader, ProgressSource.WALL_CHECKS, 10);
        assertEquals(xp + 12, view().getXp());
        assertEquals(12, view().getAchievements().get(1).getProgress());
        advance(Duration.ofDays(1));
        dispatch(leader, "perks reset");
        assertEquals(0, progress.bonus(rules(), Effect.CHECK_XP));
        dispatch(leader, "perks activate watchtower");
        assertEquals(0, progress.bonus(rules(), Effect.CHECK_XP));
        advance(Duration.ofDays(1));
        dispatch(leader, "perks activate siege");
        long before = view().getXp();
        record(leader, ProgressSource.RAID_HITS, 1);
        assertEquals(before + 3, view().getXp());
        set("season", "winter");
        AtlasConfig.getInstance().reload();
        assertEquals(0, view().getPerks().getNextChange());
        assertEquals(0, progress.bonus(rules(), Effect.RAID_XP));
        assertEquals(0, view().getAchievements().get(0).getProgress());
        assertEquals(12, view().getAchievements().get(3).getProgress());
    }

    @Test
    void tierRewardsArePinnedAcrossReloadsAndPermanentHonorsSurviveNewSeasons() {
        set("achievements.entries", List.of(
                Map.of("id", "crew", "name", "Crew", "source", "contributors", "tier", "Gold",
                        "target", 2, "points", 3, "xp", 100, "permanent", true, "title", "Pioneers"),
                Map.of("id", "first", "name", "First", "source", "level", "tier", "Gold",
                        "target", 1, "points", 7, "xp", 400, "hidden", true)));
        enable();
        record(leader, ProgressSource.MISSIONS, 1);
        record(leader, ProgressSource.MISSIONS, 1);
        assertEquals(1, view().getAchievements().size());
        assertEquals(1, view().getAchievements().get(0).getPersonal());
        set("achievements.entries", List.of(
                Map.of("id", "crew", "name", "Crew", "source", "contributors", "tier", "Gold",
                        "target", 20, "points", 999, "xp", 1, "title", "Pioneers"),
                Map.of("id", "first", "name", "First", "source", "level", "tier", "Gold",
                        "target", 1, "points", 7, "xp", 400, "hidden", true)));
        AtlasConfig.getInstance().reload();
        record(recruit, ProgressSource.MISSIONS, 1);
        record(recruit, ProgressSource.MISSIONS, 1);
        assertEquals(2, view().getLevel());
        assertEquals(504, view().getXp());
        assertEquals(2, view().getPersonalXp());
        assertEquals(30, faction.getPoints());
        assertEquals(2, view().getAchievements().size());
        messages(leader);
        dispatch(leader, "show");
        assertTrue(messages(leader).contains("Pioneers"));
        set("season", "next");
        AtlasConfig.getInstance().reload();
        record(leader, ProgressSource.MISSIONS, 1);
        assertEquals(1, view().getAchievements().size());
        assertTrue(view().getAchievements().get(0).isComplete());
        assertEquals(1, view().getXp());
    }

    @Test
    void completedPermanentGoalDoesNotStartANewSeasonOnAnUnusableAction() {
        set("achievements.entries", List.of(Map.of("id", "catch", "name", "Catch", "tier", "Gold",
                "source", "fish", "target", 1, "permanent", true, "xp", 5, "points", 1)));
        enable();
        record(leader, ProgressSource.FISH, 1);
        assertEquals(7, view().getXp());
        set("season", "winter");
        set("levels-enabled", false);
        set("quests-enabled", false);
        AtlasConfig.getInstance().reload();
        record(leader, ProgressSource.FISH, 1);
        set("season", "default");
        set("levels-enabled", true);
        AtlasConfig.getInstance().reload();
        assertEquals(7, view().getXp(), "No objective could advance during the temporary season");
        assertEquals(1, faction.getPoints());
    }

    @Test
    void existingContributorDoesNotConsumeTheLastFishBeforeAQuestIsEnabled() {
        set("levels-enabled", false);
        set("quests-enabled", false);
        set("achievements.entries", List.of(Map.of("id", "crew", "name", "Crew", "tier", "Gold",
                "source", "contributors", "target", 2, "xp", 0, "points", 1)));
        enable();
        record(leader, ProgressSource.MISSIONS, 1);
        record(leader, ProgressSource.FISH, 25);
        set("quests-enabled", true);
        AtlasConfig.getInstance().reload();
        record(leader, ProgressSource.FISH, 10);
        assertEquals(10, view().getObjectives().get(1).getProgress());
        assertEquals(1, achievement("crew").getProgress());
        record(recruit, ProgressSource.MISSIONS, 1);
        assertTrue(achievement("crew").isComplete());
    }

    @Test
    void raidOpeningAndPerkSelectionUseTheSameCommitBoundary() throws Exception {
        enable();
        record(leader, ProgressSource.WALL_CHECKS, 10);
        record(leader, ProgressSource.MISSIONS, 10);
        assertEquals(1, view().getLevel());
        Factions registry = Factions.getInstance();
        Faction attacker = registry.createFaction();
        CountDownLatch opening = new CountDownLatch(1);
        CountDownLatch finished = new CountDownLatch(1);
        Thread commandThread = Thread.currentThread();
        // Simulate a region already inside the raid transition when the leader tries to spend a slot.
        CompletableFuture<Boolean> raid = CompletableFuture.supplyAsync(() -> {
            synchronized (registry) {
                opening.countDown();
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                while (finished.getCount() != 0 && commandThread.getState() != Thread.State.BLOCKED
                        && System.nanoTime() < deadline) {
                    LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
                }
                return faction.tryStartRaidTimer(attacker);
            }
        });
        assertTrue(opening.await(5, TimeUnit.SECONDS));
        try {
            dispatch(leader, "perks activate watchtower");
        } finally {
            finished.countDown();
        }
        assertTrue(raid.get(5, TimeUnit.SECONDS));
        assertEquals(0, progress.bonus(rules(), Effect.CHECK_XP));
        assertEquals(0, view().getPerks().getNextChange());
    }

    @Test
    void perkMenuOnlyOffersChangesAllowedByTheCurrentRules() {
        set("perks.entries", List.of(
                Map.of("id", "one", "name", "One", "category", "Defense", "minimum-level", 0,
                        "effect", "check-xp", "bonus", 20),
                Map.of("id", "two", "name", "Two", "category", "Defense", "minimum-level", 0,
                        "effect", "check-xp", "bonus", 30),
                Map.of("id", "three", "name", "Three", "category", "Utility", "minimum-level", 0,
                        "effect", "travel", "bonus", 25)));
        set("perks.slots", List.of(1));
        enable();
        dispatch(leader, "perks");
        Menu menu = Menu.getMenu(leader);
        assertTrue(perkLore(menu, 0).contains("Click to activate"));
        faction.setCurrentlyRaiding(true);
        menu.menuUpdate().run();
        assertBlocked(menu, 0, "raid");
        faction.setCurrentlyRaiding(false);
        dispatch(leader, "perks activate one");
        menu.menuUpdate().run();
        assertBlocked(menu, 2, "cooldown");
        advance(Duration.ofDays(1));
        menu.menuUpdate().run();
        assertBlocked(menu, 1, "effect");
        assertBlocked(menu, 2, "slots");
    }

    @Test
    void perkMenuRespectsRestrictionsOnIndividualActivationsAndRechecksClicks() {
        set("perks.change-cooldown-seconds", 0);
        enable();
        record(leader, ProgressSource.WALL_CHECKS, 10);
        record(leader, ProgressSource.MISSIONS, 10);
        Set<String> previous = Conf.wildernessDenyCommands;
        try {
            Conf.wildernessDenyCommands = Set.of("/f perks activate watchtower");
            dispatch(leader, "perks");
            Menu menu = Menu.getMenu(leader);
            assertBlocked(menu, 0, "restricted");
            assertTrue(perkLore(menu, 1).contains("Click to activate"));
            assertTrue(menu.execute(1, null));
            Conf.wildernessDenyCommands = Set.of("/f perks activate");
            ticks(2);
            assertEquals(0, progress.bonus(rules(), Effect.RAID_XP));
            assertBlocked(menu, 1, "restricted");
            Conf.wildernessDenyCommands = Set.of();
            menu.menuUpdate().run();
            assertTrue(menu.execute(0, null));
            ticks(2);
            assertEquals(20, progress.bonus(rules(), Effect.CHECK_XP));
        } finally {
            Conf.wildernessDenyCommands = previous;
        }
    }

    private String perkLore(Menu menu, int slot) {
        return ChatColor.stripColor(menu.getInventory().getItem(slot).getItemMeta().getLore().toString());
    }

    private void assertBlocked(Menu menu, int slot, String reason) {
        String lore = perkLore(menu, slot);
        assertTrue(lore.contains(reason), lore);
        assertFalse(lore.contains("Click to activate"));
        assertFalse(lore.contains("/f perks activate"));
        assertFalse(menu.execute(slot, null));
    }

    @Test
    void achievementOnlyModeSharesCooldownAndDispatchesOneTrustedReward() {
        set("levels-enabled", false);
        set("quests-enabled", false);
        set("achievements.entries", List.of(Map.of("id", "first", "name", "First", "tier", "Gold",
                "target", 2, "source", "fish", "xp", 5, "points", 3,
                "commands", List.of("factions reward <player> <faction-id>"))));
        enable();
        AtomicInteger calls = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            assertSame(server.getConsoleSender(), sender);
            assertEquals(List.of("reward", "Alice", faction.getId()), List.of(args));
            calls.incrementAndGet();
            return true;
        });
        record(leader, ProgressSource.FISH, 1);
        record(leader, ProgressSource.FISH, 1);
        assertEquals(0, faction.getPoints());
        advance(Duration.ofSeconds(5));
        record(leader, ProgressSource.FISH, 1);
        advance(Duration.ofSeconds(5));
        record(leader, ProgressSource.FISH, 1);
        ticks(2);
        assertEquals(1, calls.get());
        assertEquals(3, faction.getPoints());
        assertEquals(0, view().getAchievements().get(0).getRewardXp());
    }

    @Test
    void questBonusPinsOnFirstCreditAndSlotReductionsDisableExcessBonuses() {
        set("perks.slots", List.of(2));
        set("perks.change-cooldown-seconds", 0);
        set("levels", List.of(Map.of("name", "First", "xp", 1, "points", 0),
                Map.of("name", "Second", "xp", 2, "points", 0)));
        enable();
        record(leader, ProgressSource.MISSIONS, 2);
        int warps = faction.getUpgrade(UpgradeType.WARPS).getExpansion();
        dispatch(leader, "perks activate scholars");
        dispatch(leader, "perks activate outposts");
        dispatch(leader, "perks activate merchant");
        assertEquals(0, progress.bonus(rules(), Effect.SHOP_DISCOUNT));
        assertEquals(warps + 2, faction.getUpgrade(UpgradeType.WARPS).getExpansion());
        record(leader, ProgressSource.FISH, 5);
        set("perks.slots", List.of(1));
        AtlasConfig.getInstance().reload();
        assertEquals(warps, faction.getUpgrade(UpgradeType.WARPS).getExpansion());
        dispatch(leader, "perks reset");
        advance(Duration.ofSeconds(5));
        record(leader, ProgressSource.FISH, 5);
        assertEquals(24, view().getObjectives().get(1).getRewardXp());
        assertEquals(46, view().getXp());
        assertEquals(1, achievement("dedicated").getProgress());
        assertEquals(1, achievement("consistent").getProgress());
        advance(Duration.ofDays(1));
        record(leader, ProgressSource.FISH, 10);
        assertEquals(2, achievement("consistent").getProgress());
    }

    private AchievementHistory.Entry achievement(String id) {
        return view().getAchievements().stream().filter(entry -> entry.getAchievement().getId().equals(id))
                .findFirst().orElseThrow();
    }

    @Test
    void slotEffectsCannotStackAndAchievementGatesSurviveConfigurationChanges() {
        set("perks.change-cooldown-seconds", 0);
        set("levels", List.of(Map.of("name", "First", "xp", 1, "points", 0)));
        set("perks.slots", List.of(2));
        set("perks.entries", List.of(
                Map.of("id", "daily", "effect", "daily-limit", "bonus", 20, "name", "Daily",
                        "category", "Bonus", "minimum-level", 1),
                Map.of("id", "veteran", "effect", "daily-limit", "bonus", 50, "name", "Veteran",
                        "category", "Bonus", "minimum-level", 1, "achievement", "watch-1")));
        enable();
        record(leader, ProgressSource.MISSIONS, 1);
        long now = GameTime.millis();
        assertEquals(PerkSelection.Result.LOCKED, progress.changePerk(rules(), "veteran", now, false));
        record(leader, ProgressSource.WALL_CHECKS, 10);
        assertEquals(PerkSelection.Result.ACTIVATED, progress.changePerk(rules(), "veteran", now, false));
        assertEquals(PerkSelection.Result.CONFLICT, progress.changePerk(rules(), "daily", now, false));
        record(leader, ProgressSource.MISSIONS, 100);
        assertEquals(125, view().getPersonalXp());
        set("achievements.enabled", false);
        AtlasConfig.getInstance().reload();
        assertEquals(0, progress.bonus(rules(), Effect.DAILY_LIMIT));
        ProgressionSettings before = rules();
        set("perks.slots", List.of(-1));
        AtlasConfig.getInstance().reload();
        assertSame(before, rules());
    }

    @Test
    void shopRevalidatesDiscountAndTravelChangesOnlyHomeAndWarpDelays() {
        set("perks.change-cooldown-seconds", 0);
        set("levels", List.of(Map.of("name", "First", "xp", 1, "points", 0),
                Map.of("name", "Second", "xp", 2, "points", 0), Map.of("name", "Third", "xp", 3, "points", 0)));
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.cost", 13);
        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.3.commands", List.of("factions reward <player>"));
        enable();
        record(leader, ProgressSource.MISSIONS, 3);
        faction.addPoints(20);
        dispatch(leader, "perks activate merchant");
        dispatch(leader, "perks activate swift");
        FactionShop shop = new FactionShop(leader);
        assertTrue(shop.getInventory().getItem(16).getItemMeta().getLore().toString().contains("12 Points"));
        dispatch(leader, "perks reset");
        assertTrue(shop.execute(16, null));
        assertEquals(20, faction.getPoints());
        dispatch(leader, "perks activate merchant");
        dispatch(leader, "perks activate swift");
        AtomicInteger calls = new AtomicInteger();
        plugin.getCommand("factions").setExecutor((sender, command, label, args) -> {
            calls.incrementAndGet();
            return true;
        });
        shop.execute(16, null);
        assertEquals(8, faction.getPoints());
        assertEquals(1, calls.get());
        WarmUpUtil.process(member(leader), WarmUpUtil.Warmup.HOME, TL.WARMUPS_NOTIFY_TELEPORT,
                "Home", calls::incrementAndGet, 4);
        ticks(59);
        assertEquals(1, calls.get());
        ticks(1);
        assertEquals(2, calls.get());
        WarmUpUtil.process(member(leader), WarmUpUtil.Warmup.FLIGHT, TL.WARMUPS_NOTIFY_TELEPORT,
                "Flight", calls::incrementAndGet, 4);
        ticks(60);
        assertEquals(2, calls.get());
    }
}
