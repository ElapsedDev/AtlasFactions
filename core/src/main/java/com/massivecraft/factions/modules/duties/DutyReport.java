package com.massivecraft.factions.modules.duties;

import com.massivecraft.factions.modules.duties.Duty.Kind;
import com.massivecraft.factions.modules.duties.Duty.State;
import lombok.Getter;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
public final class DutyReport {

    private final long weekStart;
    private final Totals total = new Totals();
    private final Map<String, Totals> members = new LinkedHashMap<>();
    private final Map<String, Totals> groups = new LinkedHashMap<>();

    public DutyReport(List<Duty> rows, long now, ZoneId zone, boolean events) {
        weekStart = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay(zone).toInstant().toEpochMilli();
        for (Duty row : rows) {
            boolean event = row.getKind() == Kind.EVENT;
            if (event && !events) continue;
            State state = row.state(now);
            if (row.closed(now)) {
                long time = state == State.DONE ? row.getCompleted() : row.getDue();
                if (time < weekStart || time > now) continue;
            }
            total.count(state, event);
            members.computeIfAbsent(row.getMember(), key -> new Totals()).count(state, event);
            if (!row.getGroup().isEmpty()) groups.computeIfAbsent(row.getGroup(), key -> new Totals()).count(state, event);
        }
    }

    @Getter
    public static final class Totals {
        private int open;
        private int scheduled;
        private int review;
        private int done;
        private int missed;
        private int attended;
        private int absent;

        private void count(State state, boolean event) {
            switch (state) {
                case SCHEDULED: scheduled++; break;
                case OPEN: open++; break;
                case REVIEW: review++; break;
                case DONE:
                    if (event) attended++;
                    else done++;
                    break;
                case MISSED:
                    if (event) absent++;
                    else missed++;
                    break;
            }
        }

        public int rate() {
            return done + missed == 0 ? 0 : done * 100 / (done + missed);
        }

        public int contributions() {
            return done + attended;
        }
    }
}
