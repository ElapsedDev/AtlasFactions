package com.massivecraft.factions.modules.duties;

import com.massivecraft.factions.config.settings.DutySettings;
import com.massivecraft.factions.modules.duties.Duty.Kind;
import com.massivecraft.factions.modules.duties.Duty.Priority;
import com.massivecraft.factions.modules.duties.Duty.State;
import com.massivecraft.factions.modules.duties.DutyBoard.Action;
import com.massivecraft.factions.modules.duties.DutyBoard.Plan;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DutyBoardTest {

    private final DutySettings rules = new DutySettings();
    private final DutyBoard board = new DutyBoard();
    private final String member = UUID.randomUUID().toString();
    private final String officer = UUID.randomUUID().toString();
    private final long monday = Instant.parse("2025-03-10T04:00:00Z").toEpochMilli();
    private final Plan task = new Plan("", List.of(member), Kind.MANUAL, Priority.NORMAL, "Inspect", 0, 1, 1, 0);

    @Test
    void inactivityCooldownStartsWithTheFirstRecipientOfTheCurrentBatch() {
        long skipped = board.pollInactivity(monday);
        long retry = board.pollInactivity(monday + 60000);
        assertFalse(board.acknowledgeInactivity(skipped, monday + 60001));
        assertTrue(board.acknowledgeInactivity(retry, monday + 60002));
        assertTrue(board.acknowledgeInactivity(retry, monday + 60003));

        long next = monday + 60002 + TimeUnit.DAYS.toMillis(1);
        assertEquals(0, board.pollInactivity(next - 1));
        assertTrue(board.pollInactivity(next) > 0);
        assertFalse(board.acknowledgeInactivity(retry, next));
    }

    @Test
    void deadlineIsExclusiveAndOnlyOneConcurrentReviewCanWin() throws Exception {
        board.assign(task, rules, monday);
        long due = board.find(1).getDue();
        assertFalse(board.act(board.find(1), Action.SUBMIT, member, false, due));
        assertTrue(board.act(board.find(1), Action.SUBMIT, member, false, due - 1));
        Duty submission = board.find(1);
        CompletableFuture<Boolean> approval = CompletableFuture.supplyAsync(
                () -> board.act(submission, Action.APPROVE, officer, true, due + 1));
        boolean returned = board.act(submission, Action.RETURN, officer, true, due + 1);
        assertTrue(approval.get(5, TimeUnit.SECONDS) != returned);
        assertEquals(returned ? State.MISSED : State.DONE, board.find(1).state(due + 1));
        assertFalse(board.act(submission, Action.APPROVE, officer, true, due + 2));
    }

    @Test
    void weeklyTotalsUseLocalMondayEvenAfterDaylightSavingAndSeparateCheckIns() {
        long start = monday - 120000;
        board.setGroup("watch", List.of(member));
        board.assign(task, rules, start);
        board.assign(task, rules, start);
        board.assign(new Plan("watch", List.of(member), Kind.EVENT, Priority.NORMAL, "Roll call", 2, 2, 1, 0), rules, start);
        assertTrue(board.act(board.find(2), Action.SUBMIT, member, false, start + 1));
        assertTrue(board.act(board.find(2), Action.APPROVE, officer, true, monday));
        assertTrue(board.act(board.find(3), Action.CHECKIN, member, false, monday));
        DutyReport local = new DutyReport(board.entries(), monday, ZoneId.of("America/New_York"), true);
        assertEquals(monday, local.getWeekStart());
        assertEquals(0, local.getTotal().getMissed());
        assertEquals(1, local.getTotal().getDone());
        assertEquals(1, local.getGroups().get("watch").getAttended());
        assertEquals(2, local.getMembers().get(member).contributions());
        DutyReport utc = new DutyReport(board.entries(), monday, ZoneOffset.UTC, false);
        assertEquals(50, utc.getTotal().rate());
        assertEquals(0, utc.getTotal().getAttended());
    }

    @Test
    void historyPruningKeepsReviewsAndNeverReusesIdsOrChangesAScheduledRoster() {
        board.assign(task, rules, monday);
        board.assign(task, rules, monday);
        assertTrue(board.act(board.find(1), Action.SUBMIT, member, false, monday));
        board.setGroup("watch", List.of(member, officer));
        Plan shifts = new Plan("watch", board.group("watch"), Kind.WALLS, Priority.HIGH, "Shift", 0, 15, 1, 3);
        long later = monday + Duration.ofDays(30).toMillis();
        assertEquals(3, board.assign(shifts, rules, later));
        assertNull(board.find(2));
        assertEquals(State.REVIEW, board.find(1).state(later));
        board.setGroup("watch", List.of(officer));
        assertEquals(0, board.assign(shifts, rules, later));
        assertEquals(member, board.find(3).getMember());
        assertEquals(officer, board.find(4).getMember());
        assertEquals(member, board.find(5).getMember());
        assertTrue(board.valid());
    }
}
