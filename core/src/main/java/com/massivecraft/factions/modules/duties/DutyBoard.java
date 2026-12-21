package com.massivecraft.factions.modules.duties;

import com.massivecraft.factions.config.settings.DutySettings;
import com.massivecraft.factions.modules.duties.Duty.Kind;
import com.massivecraft.factions.modules.duties.Duty.Priority;
import com.massivecraft.factions.modules.duties.Duty.State;
import lombok.Value;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

public final class DutyBoard {

    public enum Action { SUBMIT, APPROVE, RETURN, CANCEL, CHECKIN }

    @Value
    public static class Plan {
        String group;
        List<String> members;
        Kind kind;
        Priority priority;
        String title;
        int delay;
        int minutes;
        int goal;
        int shifts;
    }

    private static final transient Comparator<Duty> ORDER = Comparator.comparing(Duty::getPriority)
            .thenComparingLong(Duty::getDue).thenComparingLong(Duty::getId);

    private long sequence;
    private Map<String, List<String>> groups = new LinkedHashMap<>();
    private List<Duty> entries = new ArrayList<>();
    private transient long nextReminder;
    private long nextInactivity;
    private transient long inactivityBatch;

    public synchronized DutyBoard copy() {
        DutyBoard copy = new DutyBoard();
        copy.sequence = sequence;
        copy.nextInactivity = nextInactivity;
        groups.forEach((name, ids) -> copy.groups.put(name, new ArrayList<>(ids)));
        copy.entries.addAll(entries);
        return copy;
    }

    public synchronized boolean empty() {
        return sequence == 0 && groups.isEmpty() && nextInactivity == 0;
    }

    public synchronized List<Duty> entries() {
        return new ArrayList<>(entries);
    }

    public synchronized List<String> group(String name) {
        return new ArrayList<>(groups.getOrDefault(name, Collections.emptyList()));
    }

    public synchronized List<String> groups() {
        return new ArrayList<>(groups.keySet());
    }

    public static boolean validGroup(String name) {
        return name != null && name.matches("[a-z0-9][a-z0-9_-]{0,15}");
    }

    static boolean validMember(String id) {
        return id != null && id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    }

    private static boolean validMembers(List<String> ids) {
        return ids != null && !ids.isEmpty() && ids.size() <= 256 && new HashSet<>(ids).size() == ids.size()
                && ids.stream().allMatch(DutyBoard::validMember);
    }

    public synchronized boolean setGroup(String name, List<String> members) {
        if (!validGroup(name)) return false;
        if (members.isEmpty()) return groups.remove(name) != null;
        if (!validMembers(members) || (groups.size() >= 32 && !groups.containsKey(name))) return false;
        groups.put(name, new ArrayList<>(members));
        return true;
    }

    public synchronized void leave(String member, long now) {
        removeMembers(member::equals, now);
    }

    public synchronized void reconcile(Set<String> members, long now) {
        removeMembers(id -> !members.contains(id), now);
    }

    private void removeMembers(Predicate<String> departed, long now) {
        groups.values().removeIf(ids -> {
            ids.removeIf(departed);
            return ids.isEmpty();
        });
        entries.removeIf(row -> departed.test(row.getMember()) && !row.closed(now));
    }

    public synchronized int assign(Plan plan, DutySettings rules, long now) {
        if (!rules.isEnabled() || !validMembers(plan.members) || !Duty.validTitle(plan.title)
                || plan.kind == null || plan.priority == null || plan.group == null
                || (!plan.group.isEmpty() && (!rules.isGroups() || !plan.members.equals(groups.get(plan.group))))
                || plan.minutes < 1 || plan.minutes > rules.getMaxMinutes() || plan.delay < 0
                || plan.shifts < 0 || plan.shifts > rules.getMaxShifts()
                || plan.goal < 1 || plan.goal > 100000) return 0;
        boolean rotation = plan.shifts > 0;
        boolean check = plan.kind == Kind.WALLS || plan.kind == Kind.BUFFERS;
        if (rotation && (!check || !rules.isRotations() || plan.group.isEmpty())) return 0;
        if (plan.kind == Kind.EVENT && !rules.eventsEnabled()) return 0;
        if ((check || plan.kind == Kind.MISSIONS) && !rules.isTracking()) return 0;
        int count = rotation ? plan.shifts : plan.members.size();
        long span = (long) plan.minutes * (rotation ? count : 1) + plan.delay;
        if (span > rules.getMaxMinutes() || sequence > Long.MAX_VALUE - count) return 0;
        long cutoff = now - TimeUnit.DAYS.toMillis(rules.getHistoryDays());
        entries.removeIf(row -> row.closed(now) && (row.getCompleted() > 0 ? row.getCompleted() : row.getDue()) < cutoff);
        if (entries.size() + count > rules.getMaxEntries()) return 0;

        List<Duty> batch = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long start = now + TimeUnit.MINUTES.toMillis(plan.delay + (rotation ? i * plan.minutes : 0));
            String member = plan.members.get(i % plan.members.size());
            Duty entry = new Duty(sequence + i + 1, member, plan.group, plan.kind, plan.priority, plan.title,
                    start, start + TimeUnit.MINUTES.toMillis(plan.minutes), plan.goal, 0, 0, 0);
            if (!entry.valid()) return 0;
            batch.add(entry);
        }
        sequence += count;
        entries.addAll(batch);
        return count;
    }

    public synchronized Duty find(long id) {
        for (Duty row : entries) if (row.getId() == id) return row;
        return null;
    }

    public synchronized boolean act(Duty selected, Action action, String actor, boolean manager, long now) {
        if (selected == null || selected.closed(now)) return false;
        boolean own = selected.getMember().equals(actor);
        for (int i = 0; i < entries.size(); i++) {
            // Immutable replacements invalidate delayed clicks, even after a return and resubmission.
            if (entries.get(i) != selected) continue;
            if (action == Action.CANCEL && manager) {
                entries.remove(i);
                return true;
            }
            if (selected.state(now) == State.REVIEW && manager && !own) {
                if (action == Action.APPROVE) {
                    // The wall clock can move backwards. Keep the submission reviewable until it catches up.
                    if (now < selected.getSubmitted()) return false;
                    entries.set(i, selected.advance(1, now));
                } else if (action == Action.RETURN) {
                    entries.set(i, selected.submit(0));
                } else return false;
                return true;
            }
            if (!own || selected.state(now) != State.OPEN) return false;
            if (action == Action.SUBMIT && selected.getKind() == Kind.MANUAL) entries.set(i, selected.submit(now));
            else if (action == Action.CHECKIN && selected.getKind() == Kind.EVENT) entries.set(i, selected.advance(1, now));
            else return false;
            return true;
        }
        return false;
    }

    public synchronized Duty credit(String member, Kind kind, int units, long now) {
        if (units <= 0 || kind == Kind.MANUAL || kind == Kind.EVENT) return null;
        int best = -1;
        for (int i = 0; i < entries.size(); i++) {
            Duty row = entries.get(i);
            if (row.getKind() == kind && row.getMember().equals(member) && row.state(now) == State.OPEN
                    && (best < 0 || ORDER.compare(row, entries.get(best)) < 0)) best = i;
        }
        if (best < 0) return null;
        Duty updated = entries.get(best).advance(units, now);
        entries.set(best, updated);
        return updated;
    }

    public synchronized boolean reminderDue(long now, int minutes) {
        if (minutes <= 0 || now < nextReminder) return false;
        nextReminder = now + TimeUnit.MINUTES.toMillis(minutes);
        return true;
    }

    public synchronized long pollInactivity(long now) {
        return now < nextInactivity ? 0 : ++inactivityBatch;
    }

    // A skipped or retired entity task must not consume the daily notice. All recipients share the same batch.
    public synchronized boolean acknowledgeInactivity(long batch, long now) {
        if (batch == 0 || batch != inactivityBatch) return false;
        if (now >= nextInactivity) nextInactivity = now + TimeUnit.DAYS.toMillis(1);
        return true;
    }

    public boolean valid() {
        if (entries == null || groups == null || groups.size() > 32 || entries.size() > 4096
                || sequence < 0 || nextInactivity < 0) return false;
        for (Map.Entry<String, List<String>> group : groups.entrySet()) {
            if (!validGroup(group.getKey()) || !validMembers(group.getValue())) return false;
        }
        long previous = 0;
        for (Duty row : entries) {
            if (row == null || !row.valid() || row.getId() <= previous || row.getId() > sequence) return false;
            previous = row.getId();
        }
        return true;
    }
}
