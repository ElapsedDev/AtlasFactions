package com.massivecraft.factions.modules.checks;

import com.massivecraft.factions.config.settings.CheckSettings;
import lombok.Value;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One pair of check timers and a bounded, newest-first log per faction. */
public final class DefenseChecks {

    @Value
    public static class Entry {
        CheckType type;
        String memberId;
        long time;

        private boolean valid() {
            if (type == null || memberId == null || time <= 0) return false;
            return UUID.fromString(memberId).toString().equals(memberId);
        }
    }

    @Value
    public static class Status {
        Entry last;
        long remaining;
        boolean paused;
    }

    private static final class CheckClock {
        private long started;
        private long pausedAt;
        private Entry last;
        private boolean reminded;
        private boolean overdue;

        // Scheduled callbacks can be discarded on reload. Only completed attempts survive a save.
        private transient Status notice;

        private void copyFrom(CheckClock source) {
            started = source.started;
            pausedAt = source.pausedAt;
            last = source.last;
            reminded = source.reminded;
            overdue = source.overdue;
        }

        private void update(boolean paused, long now) {
            if (paused) {
                notice = null;
                if (started != 0 && pausedAt == 0) pausedAt = Math.max(started, now);
                return;
            }
            if (started == 0) started = now;
            if (pausedAt != 0) {
                started += Math.max(0, now - pausedAt);
                pausedAt = 0;
            }
        }

        private long remaining(CheckSettings.Rules rules, long now) {
            long end = pausedAt == 0 ? now : pausedAt;
            long elapsed = started == 0 ? 0 : Math.max(0, end - started);
            return Math.max(0, rules.getInterval() - elapsed);
        }

        private boolean valid(CheckType type) {
            return started >= 0 && pausedAt >= 0 && (pausedAt == 0 || (started > 0 && pausedAt >= started))
                    && (last == null || (last.valid() && last.type == type && last.time <= started));
        }
    }

    private final CheckClock walls = new CheckClock();
    private final CheckClock buffers = new CheckClock();
    private final List<Entry> history = new ArrayList<>();

    public synchronized DefenseChecks copy() {
        DefenseChecks copy = new DefenseChecks();
        copy.walls.copyFrom(walls);
        copy.buffers.copyFrom(buffers);
        copy.history.addAll(history);
        return copy;
    }

    private CheckClock timer(CheckType type) {
        return type == CheckType.WALLS ? walls : buffers;
    }

    /** Read one countdown without starting a timer, changing reminder state or copying the history. */
    public synchronized Status preview(CheckType type, CheckSettings.Rules rules, boolean paused, long now) {
        CheckClock clock = new CheckClock();
        clock.copyFrom(timer(type));
        clock.update(paused, now);
        return new Status(clock.last, clock.remaining(rules, now), paused);
    }

    public synchronized Status status(CheckType type, CheckSettings.Rules rules, boolean paused, long now) {
        CheckClock timer = timer(type);
        timer.update(paused, now);
        return new Status(timer.last, timer.remaining(rules, now), paused);
    }

    public synchronized Status poll(CheckType type, CheckSettings.Rules rules, boolean paused, long now) {
        CheckClock timer = timer(type);
        timer.update(paused, now);
        if (paused) return null;
        long remaining = timer.remaining(rules, now);
        if (remaining == 0) {
            if (timer.overdue || !rules.isNotifyOverdue()) return null;
        } else {
            // A longer interval after a reload can move an overdue check back into its warning window.
            timer.overdue = false;
            if (remaining > rules.getReminder()) {
                timer.notice = null;
                timer.reminded = false;
                return null;
            }
            if (timer.reminded) return null;
        }
        // Replace an unacknowledged batch on the next poll, invalidating its late callbacks.
        timer.notice = new Status(timer.last, remaining, false);
        return timer.notice;
    }

    public synchronized boolean isCurrent(CheckType type, Status notice) {
        CheckClock clock = timer(type);
        return notice != null && clock.notice == notice;
    }

    /** Accept only the current batch. Later recipients in the same batch can still deliver it. */
    public synchronized boolean acknowledge(CheckType type, Status notice) {
        if (!isCurrent(type, notice)) return false;
        CheckClock clock = timer(type);
        if (notice.remaining == 0) clock.overdue = true;
        else clock.reminded = true;
        return true;
    }

    /** Returns the faction-wide cooldown remaining, or zero when the check was accepted. */
    public synchronized long confirm(CheckType type, String memberId, long cooldown, int historyLimit, long now) {
        CheckClock timer = timer(type);
        if (timer.last != null) {
            long remaining = cooldown - (now - timer.last.time);
            if (remaining > 0) return remaining;
        }
        timer.notice = null;
        timer.started = now;
        timer.pausedAt = 0;
        timer.last = new Entry(type, memberId, now);
        timer.reminded = false;
        timer.overdue = false;
        history.add(0, timer.last);
        if (history.size() > historyLimit) history.subList(historyLimit, history.size()).clear();
        return 0;
    }

    public synchronized List<Entry> history() {
        return new ArrayList<>(history);
    }

    public synchronized boolean isEmpty() {
        return walls.started == 0 && buffers.started == 0 && history.isEmpty();
    }

    public synchronized boolean isValid() {
        if (walls == null || !walls.valid(CheckType.WALLS) || buffers == null || !buffers.valid(CheckType.BUFFERS)
                || history == null || history.size() > 1000) return false;
        for (Entry entry : history) {
            if (entry == null || !entry.valid()) return false;
        }
        return true;
    }
}
