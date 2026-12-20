package com.massivecraft.factions.modules.competition;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.FactionValue;
import lombok.Value;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Accumulate only intervals bracketed by two complete scans under the same rules. */
public final class Standings {

    private FactionTopSettings previous;
    private Faction leader;
    private long last;

    @Value
    private static class Row {
        MemoryFaction faction;
        long score;
    }

    public void reset() {
        previous = null;
        leader = null;
    }

    public void record(FactionTopSettings rules, long now, List<Faction> roster) {
        if (!rules.isEnabled() || !rules.isHistoryEnabled()) {
            reset();
            return;
        }
        List<Row> rows = new ArrayList<>();
        Factions factions = Factions.getInstance();
        for (Faction faction : roster) {
            if (faction.isSystemFaction() || factions.getFactionById(faction.getId()) != faction) continue;
            FactionValue value = ValueData.get(faction.getId());
            if (!(faction instanceof MemoryFaction) || value == null || !value.isVerified()
                    || !faction.getId().equals(value.getId()) || value.getLastCheckValue() < 0
                    || !((MemoryFaction) faction).getTopHistory().accepts(now)) {
                reset();
                return;
            }
            rows.add(new Row((MemoryFaction) faction, value.getLastCheckValue()));
        }
        rows.sort(Comparator.comparingLong(Row::getScore).reversed().thenComparing(row -> row.faction.getId()));
        if (rows.isEmpty() || rules != AtlasConfig.getInstance().getFactionTop()) {
            reset();
            return;
        }
        Row first = rows.get(0);
        Faction winner = first.score > 0 && (rows.size() == 1 || rows.get(1).score < first.score)
                ? first.faction : null;
        long gap = now - last;
        boolean continuous = previous == rules && leader != null && leader == winner
                && gap > 0 && gap <= rules.getMaxGapSeconds() * 1000L;
        int rank = 0;
        for (Row row : rows) {
            row.faction.getTopHistory().record(now, row.score, ++rank,
                    continuous && row.faction == winner ? gap : 0, rules.getHistoryLimit());
        }
        leader = winner;
        previous = rules;
        last = now;
    }
}
