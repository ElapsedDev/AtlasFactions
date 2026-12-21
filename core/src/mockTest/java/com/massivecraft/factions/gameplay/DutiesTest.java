package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.DutySettings;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.duties.Duty;
import com.massivecraft.factions.modules.duties.Duty.State;
import com.massivecraft.factions.modules.duties.DutyBoard;
import com.massivecraft.factions.modules.duties.DutyReport;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionProgress;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.tasks.MessageReminders;
import org.bukkit.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DutiesTest extends GameplayTest {

    private PlayerMock leader;
    private PlayerMock builder;
    private MemoryFaction team;
    private DutyBoard board;

    @BeforeEach
    void prepare() {
        leader = player("Alice", Permission.CREATE, Permission.MENU, Permission.TASKS, Permission.TASKS_MANAGE,
                Permission.ATTENDANCE, Permission.ATTENDANCE_TEAM, Permission.CHECK, Permission.CHECK_BUFFERS);
        builder = player("Bob", Permission.MENU, Permission.TASKS, Permission.TASKS_MANAGE, Permission.ATTENDANCE,
                Permission.ATTENDANCE_TEAM, Permission.CHECK, Permission.CHECK_WALLS);
        team = (MemoryFaction) create(leader, "Ember");
        member(builder).setFaction(team, false);
        member(builder).setRole(Role.NORMAL);
        board = team.getDuties();
        messages(leader);
        messages(builder);
    }

    private void set(String key, Object value) {
        ConfigurationTestFiles.set(plugin, "factions.yml", key, value);
    }

    private State state(int id) {
        Duty duty = board.find(id);
        assertNotNull(duty, () -> messages(leader));
        return duty.state(GameTime.millis());
    }

    private Menu menu(PlayerMock player, MenuType type) {
        Menu menu = Menu.getMenu(player);
        assertNotNull(menu, () -> messages(player));
        assertEquals(type, menu.getType());
        return menu;
    }

    private DutyReport.Totals weekly() {
        return new DutyReport(board.entries(), GameTime.millis(), ZoneOffset.UTC, true).getTotal();
    }

    @Test
    void dashboardSubmissionAndDelayedReviewRespectCurrentMembershipAndRank() {
        dispatch(leader, "tasks assign Bob 5 high Repair west wall");
        assertEquals(State.OPEN, state(1));
        dispatch(builder, "menu");
        assertTrue(Menu.getMenu(builder).execute(29, null));
        ticks(2);
        Menu mine = menu(builder, MenuType.TASKS);
        assertFalse(mine.execute(30, null));
        assertTrue(mine.execute(0, null));
        ticks(2);
        assertEquals(State.REVIEW, state(1));
        dispatch(leader, "tasks team");
        assertTrue(menu(leader, MenuType.TASKS).execute(0, null));
        member(leader).setRole(Role.NORMAL);
        ticks(2);
        assertEquals(State.REVIEW, state(1));
        member(leader).setRole(Role.LEADER);
        dispatch(leader, "tasks team");
        assertTrue(menu(leader, MenuType.TASKS).execute(0, null));
        dispatch(leader, "tasks return 1");
        dispatch(builder, "tasks submit 1");
        ticks(2);
        assertEquals(State.REVIEW, state(1));
        advance(Duration.ofMinutes(6));
        dispatch(leader, "tasks approve 1");
        assertEquals(State.DONE, state(1));
        assertEquals(100, weekly().rate());
    }

    @Test
    void roleAndPermissionAreBothRequiredAndManagersCannotApproveTheirOwnWork() {
        dispatch(builder, "tasks assign Alice 1 low Test");
        dispatch(builder, "attendance team");
        assertNull(Menu.getMenu(builder));
        assertTrue(board.empty());
        member(builder).setRole(Role.MODERATOR);
        builder.addAttachment(plugin, Permission.TASKS_MANAGE.node, false);
        dispatch(builder, "tasks assign Alice 1 low Test");
        assertTrue(board.empty());
        dispatch(builder, "attendance team");
        menu(builder, MenuType.ATTENDANCE);
        dispatch(leader, "tasks assign Alice 1 normal Refill");
        dispatch(builder, "tasks submit 1");
        assertEquals(State.OPEN, state(1));
        dispatch(leader, "tasks submit 1");
        dispatch(leader, "tasks approve 1");
        dispatch(builder, "tasks approve 1");
        assertEquals(State.REVIEW, state(1));
        dispatch(leader, "tasks cancel 1");
        assertNull(board.find(1));
    }

    @Test
    void eventCheckInIsPersonalWindowedAndCountedSeparatelyFromDuties() {
        dispatch(leader, "tasks group east Bob Alice");
        dispatch(leader, "tasks event @east 1 2 Base inspection");
        dispatch(leader, "attendance checkin 1");
        dispatch(builder, "attendance checkin 1");
        assertEquals(State.SCHEDULED, state(1));
        advance(Duration.ofMinutes(1));
        dispatch(leader, "attendance checkin 1");
        assertEquals(State.OPEN, state(1));
        dispatch(builder, "menu");
        assertTrue(Menu.getMenu(builder).execute(33, null));
        ticks(2);
        assertTrue(menu(builder, MenuType.ATTENDANCE).execute(1, null));
        ticks(2);
        dispatch(builder, "attendance checkin 1");
        assertEquals(State.DONE, state(1));
        advance(Duration.ofMinutes(2));
        dispatch(leader, "attendance checkin 2");
        assertEquals(State.MISSED, state(2));
        assertEquals(1, weekly().getAbsent());
        assertEquals(1, weekly().getAttended());
        assertEquals(0, weekly().getMissed());
        assertEquals(0, weekly().getDone());
        dispatch(leader, "attendance groups");
        assertTrue(menu(leader, MenuType.ATTENDANCE).getInventory().getItem(0).getItemMeta().getDisplayName().contains("east"));
        dispatch(builder, "attendance history");
        assertTrue(menu(builder, MenuType.ATTENDANCE).getInventory().getItem(0).getItemMeta().getDisplayName().contains("inspection"));
    }

    @Test
    void aConcurrentSaveCannotSeeAnAcceptedCheckWithoutItsDutyCredit() throws Exception {
        prepareWallDuty();
        // The JSON save holds the faction monitor as it copies the board and defense history.
        whileBlocked(team, () -> dispatch(builder, "check walls"), () -> {
            DutyBoard saved = board.copy();
            int checks = team.getDefenseChecks().copy().history().size();
            assertEquals(checks, saved.find(1).getProgress(), "save split the check from its duty");
        });
        assertEquals(1, team.getDefenseChecks().history().size());
        assertEquals(State.DONE, state(1));
    }

    @Test
    void aCheckAcceptedJustBeforeTheDeadlineUsesTheSameInstantForDutyCredit() throws Exception {
        prepareWallDuty();
        advance(Duration.ofMillis(59999));
        long accepted = GameTime.millis();
        // Recording activity occurs between check acceptance and duty credit.
        whileBlocked(team.getMemberStats().get(member(builder).getId()), () -> dispatch(builder, "check walls"),
                () -> advance(Duration.ofMillis(1)));
        assertEquals(accepted, team.getDefenseChecks().history().get(0).getTime());
        assertEquals(accepted, board.find(1).getCompleted());
    }

    private void prepareWallDuty() {
        Location base = new Location(builder.getWorld(), -17, 70, -1);
        Board.getInstance().setFactionAt(team, new FLocation(base));
        team.setBaseRegion(new Region());
        team.getBaseRegion().addClaim(new FLocation(base));
        builder.teleport(base);
        dispatch(leader, "tasks track Bob walls 1 1 high Inspect");
        assertEquals(State.OPEN, state(1));
    }

    private void whileBlocked(Object monitor, Runnable action, Runnable inspect) throws Exception {
        assertNotNull(monitor);
        CountDownLatch acquired = new CountDownLatch(1);
        Thread command = Thread.currentThread();
        CompletableFuture<Void> observer = CompletableFuture.runAsync(() -> {
            synchronized (monitor) {
                acquired.countDown();
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                while (System.nanoTime() < deadline) {
                    ThreadInfo info = ManagementFactory.getThreadMXBean().getThreadInfo(command.threadId());
                    if (info.getThreadState() == Thread.State.BLOCKED
                            && info.getLockOwnerId() == Thread.currentThread().threadId()) {
                        inspect.run();
                        return;
                    }
                    LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
                }
                throw new AssertionError("Action never reached the expected monitor");
            }
        });
        assertTrue(acquired.await(5, TimeUnit.SECONDS));
        action.run();
        observer.get(6, TimeUnit.SECONDS);
    }

    @Test
    void onlyAcceptedChecksCreditTheHighestPriorityCurrentShift() {
        dispatch(leader, "tasks group east Bob Alice");
        dispatch(leader, "tasks track Bob walls 1 2 low Other");
        dispatch(leader, "tasks rotate @east walls 5 3");
        assertEquals(State.OPEN, state(2));
        assertEquals(State.SCHEDULED, state(3));
        assertEquals(member(builder).getId(), board.find(4).getMember());
        dispatch(builder, "check walls");
        assertEquals(State.OPEN, state(2));
        Location base = new Location(builder.getWorld(), -17, 70, -1);
        Board.getInstance().setFactionAt(team, new FLocation(base));
        team.setBaseRegion(new Region());
        team.getBaseRegion().addClaim(new FLocation(base));
        builder.teleport(base);
        dispatch(builder, "check walls");
        dispatch(builder, "check walls");
        assertEquals(State.DONE, state(2));
        assertEquals(State.OPEN, state(1));
        assertEquals(State.SCHEDULED, state(4));
        advance(Duration.ofMinutes(5));
        assertEquals(State.MISSED, state(1));
        assertEquals(State.OPEN, state(3));
        assertEquals(50, weekly().rate());
        Location buffer = base.clone().add(16, 0, 0);
        Board.getInstance().setFactionAt(team, new FLocation(buffer));
        leader.teleport(buffer);
        dispatch(leader, "tasks track Alice buffers 1 5 high Outer patrol");
        dispatch(leader, "check buffers");
        assertEquals(State.DONE, state(5));
    }

    @Test
    void aConcurrentSaveSeesMissionAndDutyProgressTogether() throws Exception {
        startMissionDuty(2);
        whileBlocked(team, this::contributeUnit, () -> {
            int mission = team.getMissionStatus().getCurrentStatus();
            assertEquals(mission, board.copy().find(1).getProgress(), "save split the mission from its duty");
        });
        assertEquals(1, team.getMissionStatus().getCurrentStatus());
        assertEquals(1, board.find(1).getProgress());
    }

    @Test
    void aMissionAcceptedBeforeTheDeadlineKeepsItsDutyCredit() throws Exception {
        startMissionDuty(1);
        advance(Duration.ofMillis(59999));
        long accepted = GameTime.millis();
        whileBlocked(team.getMemberStats().get(member(builder).getId()), this::contributeUnit,
                () -> advance(Duration.ofMillis(1)));
        assertNull(team.getMissionStatus());
        assertEquals(accepted, board.find(1).getCompleted());
    }

    private void startMissionDuty(int units) {
        dispatch(leader, "tasks track Bob missions " + units + " 1 high Gather");
        assertEquals(State.OPEN, state(1));
        team.setMissionType(MissionType.EXP_GAINED);
        team.setMissionStatus(new Mission(MissionType.EXP_GAINED, units, List.of(), "gather"));
    }

    private void contributeUnit() {
        assertTrue(MissionProgress.contribute(builder, MissionType.EXP_GAINED, 1));
    }

    private void enableDutyQuest(String source) {
        set("duties.rewards", true);
        set("progression.enabled", true);
        set("progression.sources", List.of(
                Map.of("source", "tasks", "xp", 100, "daily-limit", 3, "cooldown-seconds", 0),
                Map.of("source", source, "xp", 5, "daily-limit", 3, "cooldown-seconds", 0)));
        set("progression.quests", List.of(Map.of("id", "patrol", "name", "Patrol", "period", "weekly",
                "source", source, "target", 2, "minimum-level", 1, "xp", 25, "points", 5)));
        AtlasConfig.getInstance().reload();
        assertTrue(questView().getObjectives().get(0).isLocked());
    }

    private FactionProgress.View questView() {
        return team.getProgress().view(AtlasConfig.getInstance().getFaction().getProgression(),
                member(builder).getId(), GameTime.millis());
    }

    private void assertQuestJustUnlocked() {
        FactionProgress.View view = questView();
        assertEquals(105, view.getXp());
        assertFalse(view.getObjectives().get(0).isLocked());
        assertEquals(0, view.getObjectives().get(0).getProgress());
    }

    @Test
    void dutyXpCannotUnlockAndAdvanceAMissionQuestInOneAction() {
        enableDutyQuest("mission-completions");
        startMissionDuty(1);
        contributeUnit();
        assertEquals(State.DONE, state(1));
        assertQuestJustUnlocked();
        team.setMissionType(MissionType.EXP_GAINED);
        team.setMissionStatus(new Mission(MissionType.EXP_GAINED, 1, List.of(), "next"));
        contributeUnit();
        assertEquals(1, questView().getObjectives().get(0).getProgress());
    }

    @Test
    void dutyXpCannotUnlockAndAdvanceACheckQuestInOneAction() {
        enableDutyQuest("wall-checks");
        prepareWallDuty();
        dispatch(builder, "check walls");
        assertEquals(State.DONE, state(1));
        assertQuestJustUnlocked();
        advance(Duration.ofHours(1));
        dispatch(builder, "check walls");
        assertEquals(1, questView().getObjectives().get(0).getProgress());
    }

    @Test
    void missionsOnlyCountAcceptedUnitsAndNeverSpillIntoAnotherAssignment() {
        dispatch(leader, "tasks track Bob missions 4 5 high Gather");
        dispatch(leader, "tasks track Bob missions 2 5 normal Gather");
        team.setMissionType(MissionType.EXP_GAINED);
        team.setMissionStatus(new Mission(MissionType.EXP_GAINED, 3, List.of(), "gather"));
        assertFalse(MissionProgress.contribute(builder, MissionType.BLOCK_PLACE, 5));
        assertTrue(MissionProgress.contribute(builder, MissionType.EXP_GAINED, 12));
        assertEquals(3, board.find(1).getProgress());
        assertEquals(0, board.find(2).getProgress());
    }

    @Test
    void aMemberNamedAllCannotTurnAnIndividualAssignmentIntoABroadcast() {
        PlayerMock all = player("All", Permission.TASKS);
        member(all).setFaction(team, false);
        for (String command : List.of("assign All 5 high Repair", "track ALL walls 1 5 high Inspect",
                "event all 0 2 Meeting")) {
            dispatch(leader, "tasks " + command);
            assertTrue(board.entries().isEmpty(), command);
            assertTrue(messages(leader).contains("player:All"));
        }
        dispatch(leader, "tasks assign player:All 5 high Repair");
        assertEquals(1, board.entries().size());
        assertEquals(member(all).getId(), board.find(1).getMember());
        dispatch(leader, "tasks event * 0 2 Meeting");
        assertEquals(4, board.entries().size());
        dispatch(leader, "tasks group east All Bob");
        assertEquals(List.of(member(all).getId(), member(builder).getId()), board.group("east"));
    }

    @Test
    void malformedAndOversizeRequestsAreAtomicAndLeavingCleansOnlyPendingWork() {
        set("duties.max-entries", 3);
        AtlasConfig.getInstance().reload();
        for (String input : List.of("group east Bob Bob", "group east Bob Missing", "assign Bo 10 high Partial",
                "assign Bob 2 other Unknown", "assign all 0 high Invalid", "assign Bob 2 high &cColor",
                "rotate @east walls 1 3", "event Bob 10080 2 Over", "track Bob manual 1 5 high Invalid")) {
            dispatch(leader, "tasks " + input);
            assertTrue(board.empty(), input);
        }
        dispatch(leader, "tasks group east Bob Alice");
        dispatch(leader, "tasks assign Bob 1 high Miss");
        advance(Duration.ofMinutes(1));
        dispatch(leader, "tasks assign @east 2 high Refill");
        dispatch(leader, "tasks assign all 1 normal Extra");
        assertEquals(3, board.entries().size());
        dispatch(builder, "tasks submit 2");
        member(builder).resetFactionData(false);
        assertEquals(List.of(member(leader).getId()), board.group("east"));
        assertNull(board.find(2));
        assertEquals(State.MISSED, state(1));
        assertEquals(State.OPEN, state(3));
    }

    @Test
    void reloadDisablesOpenViewsAndIndividualFeaturesWithoutErasingData() {
        dispatch(leader, "tasks event Bob 0 5 Inspection");
        dispatch(builder, "attendance");
        assertTrue(menu(builder, MenuType.ATTENDANCE).execute(1, null));
        for (String option : List.of("events", "tracking", "groups", "attendance")) set("duties." + option, false);
        AtlasConfig.getInstance().reload();
        ticks(2);
        dispatch(builder, "attendance checkin 1");
        dispatch(leader, "tasks group alpha Bob");
        dispatch(leader, "tasks event Bob 0 1 Another");
        dispatch(leader, "tasks track Bob walls 1 5 low Another");
        assertTrue(board.groups().isEmpty());
        assertEquals(1, board.entries().size());
        assertEquals(State.OPEN, state(1));
        set("duties.enabled", false);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "tasks assign Bob 3 normal Disabled");
        assertEquals(1, board.entries().size());
        dispatch(builder, "menu");
        assertFalse(Menu.getMenu(builder).execute(29, null));
        assertFalse(Menu.getMenu(builder).execute(33, null));
    }

    @Test
    void remindersRespectPermissionsAndInterval() {
        dispatch(leader, "tasks assign all 30 high Patrol");
        leader.addAttachment(plugin, Permission.TASKS.node, false);
        messages(builder);
        messages(leader);
        new MessageReminders().run();
        ticks(2);
        assertTrue(messages(builder).contains("open duties"));
        assertFalse(messages(leader).contains("open duties"));
        new MessageReminders().run();
        ticks(2);
        assertFalse(messages(builder).contains("open duties"));
    }

    @Test
    void anUndeliveredInactivityNoticeRetriesWhenReviewersBecomeEligible() {
        set("duties.inactive-days", 2);
        AtlasConfig.getInstance().reload();
        PlayerMock second = player("Casey", Permission.ATTENDANCE, Permission.ATTENDANCE_TEAM);
        member(second).setFaction(team, false);
        member(second).setRole(Role.NORMAL);
        assertTrue(builder.disconnect());
        advance(Duration.ofDays(3));
        member(leader).setRole(Role.NORMAL);
        new MessageReminders().run();
        ticks(2);
        assertFalse(messages(leader).contains("away for at least"));
        assertFalse(messages(second).contains("away for at least"));

        member(leader).setRole(Role.LEADER);
        member(second).setRole(Role.MODERATOR);
        advance(Duration.ofMinutes(1));
        new MessageReminders().run();
        ticks(2);
        assertTrue(messages(leader).contains("away for at least 2 days"));
        assertTrue(messages(second).contains("away for at least 2 days"));
        advance(Duration.ofMinutes(1));
        new MessageReminders().run();
        ticks(2);
        assertFalse(messages(leader).contains("away for at least"));
        assertFalse(messages(second).contains("away for at least"));
    }

    @Test
    void inactivitySummaryIsPrivateAndLimitedToOnePerDay() {
        set("duties.inactive-days", 2);
        AtlasConfig.getInstance().reload();
        assertTrue(builder.disconnect());
        advance(Duration.ofDays(3));
        messages(leader);
        new MessageReminders().run();
        ticks(2);
        assertTrue(messages(leader).contains("away for at least 2 days"));
        new MessageReminders().run();
        ticks(2);
        assertFalse(messages(leader).contains("away for at least"));
        advance(Duration.ofDays(1));
        leader.addAttachment(plugin, Permission.ATTENDANCE_TEAM.node, false);
        new MessageReminders().run();
        ticks(2);
        assertFalse(messages(leader).contains("away for at least"));
    }

    @Test
    void malformedConfigIsRejectedAndAltsDoNotReceiveAssignments() {
        set("duties.rotations", false);
        AtlasConfig.getInstance().reload();
        member(builder).setAlt(true);
        dispatch(leader, "tasks assign all 1 normal Refill");
        assertEquals(1, board.entries().size());
        assertEquals(member(leader).getId(), board.find(1).getMember());
        dispatch(leader, "tasks group east Alice");
        dispatch(leader, "tasks rotate @east walls 5 2");
        assertEquals(1, board.entries().size());
        dispatch(builder, "attendance");
        assertNull(Menu.getMenu(builder));
        DutySettings previous = AtlasConfig.getInstance().getDuties();
        set("duties.max-entries", 0);
        AtlasConfig.getInstance().reload();
        assertSame(previous, AtlasConfig.getInstance().getDuties());
        set("duties.max-entries", 100);
        set("duties.enabled", "false");
        AtlasConfig.getInstance().reload();
        assertSame(previous, AtlasConfig.getInstance().getDuties());
    }

    @Test
    void onlyApprovedWorkReceivesOptInCreditOnce() {
        set("member-stats.metrics", List.of("tasks"));
        set("progression.enabled", true);
        set("progression.quests-enabled", false);
        set("progression.sources", List.of(Map.of("source", "tasks", "xp", 5, "daily-limit", 3, "cooldown-seconds", 0)));
        set("duties.rewards", true);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "tasks event Bob 0 5 Inspection");
        dispatch(builder, "attendance checkin 1");
        dispatch(leader, "tasks assign Bob 5 normal Repair");
        dispatch(builder, "tasks submit 2");
        String id = member(builder).getId();
        assertEquals(0, team.getProgress().memberXp(AtlasConfig.getInstance().getFaction().getProgression(), id));
        dispatch(leader, "tasks approve 2");
        Duty result = board.find(2);
        dispatch(leader, "tasks approve 2");
        assertSame(result, board.find(2));
        assertEquals(5, team.getProgress().memberXp(AtlasConfig.getInstance().getFaction().getProgression(), id));
        assertEquals(1, MemberActivity.snapshot(team, id, ActivityPeriod.SEASON, GameTime.millis()).get("tasks").intValue());
    }
}
