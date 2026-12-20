package com.massivecraft.factions.gateway;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.modules.competition.RaidReports;
import com.massivecraft.factions.modules.competition.RaidReports.Report;
import com.massivecraft.factions.persist.MemoryFaction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

final class StaffSnapshot {

    private static final int LIMIT = 50;

    private StaffSnapshot() {}

    static Map<String, Object> capture() {
        Map<String, Object> data = new HashMap<>();
        RaidSettings rules = AtlasConfig.getInstance().getRaid();
        if (rules.isReportsEnabled() && rules.isReportsGateway()) data.put("raids", recent(rules));
        return data;
    }

    private static List<Map<String, Object>> recent(RaidSettings rules) {
        // Both sides can retain a completed report. Faction identities survive renames.
        TreeSet<Report> latest = new TreeSet<>(Comparator
                .comparingLong((Report r) -> r.getEnded() == 0 ? Long.MAX_VALUE : r.getEnded()).reversed()
                .thenComparing(Comparator.comparingLong(Report::getStarted).reversed())
                .thenComparing(Report::getAttackerId).thenComparing(Report::getDefenderId));
        for (Faction faction : Factions.getInstance().getAllFactions()) {
            if (!(faction instanceof MemoryFaction) || !faction.isNormal()) continue;
            MemoryFaction owner = (MemoryFaction) faction;
            if (owner.getRaidReports().isEmpty()) continue;
            RaidReports.Snapshot snapshot = owner.raidSnapshot(Math.min(LIMIT, rules.getReportLimit()));
            for (Report report : snapshot.getActive()) {
                if (report.defending(faction)) latest.add(report);
            }
            latest.addAll(snapshot.getHistory());
            while (latest.size() > LIMIT) latest.pollLast();
        }
        List<Report> ordered = new ArrayList<>(latest);
        List<Map<String, Object>> rows = GatewaySnapshot.reports(ordered);
        for (int i = 0; i < rows.size(); i++) {
            Report report = ordered.get(i);
            String identity = report.getAttackerId() + "|" + report.getDefenderId() + "|" + report.getStarted();
            Map<String, Object> row = rows.get(i);
            row.put("id", GatewayAuth.fingerprint(identity).substring(0, 16));
            row.remove("opening");
            row.remove("closing");
        }
        return rows;
    }
}
