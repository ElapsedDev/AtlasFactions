package com.massivecraft.factions.modules.competition;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.structure.RaidTimer;
import lombok.Getter;
import lombok.Value;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The defender owns the active encounter. Both sides retain the same completed observations. */
public final class RaidReports {

    private Report active;
    private final List<Report> history = new ArrayList<>();

    @Value
    public static class Snapshot {
        boolean timerActive;
        List<Report> active;
        List<Report> history;
    }

    @Value
    public static class Participant {
        boolean attacker;
        int hits;
        int kills;
        int deaths;
    }

    @Getter
    public static final class Report {
        private String attackerId;
        private String defenderId;
        private String attacker;
        private String defender;
        private long started;
        private long lastHit;
        private long lastKill;
        private long breach;
        private long ended;
        private long opening = -1;
        private long closing = -1;
        private int hits;
        private int attackerKills;
        private int defenderKills;
        private String result = "active";
        private boolean truncated;
        private final Map<UUID, Participant> participants = new LinkedHashMap<>();

        private Report() {
        }

        private Report(Report source) {
            attackerId = source.attackerId;
            defenderId = source.defenderId;
            attacker = source.attacker;
            defender = source.defender;
            started = source.started;
            lastHit = source.lastHit;
            lastKill = source.lastKill;
            breach = source.breach;
            ended = source.ended;
            opening = source.opening;
            closing = source.closing;
            hits = source.hits;
            attackerKills = source.attackerKills;
            defenderKills = source.defenderKills;
            result = source.result;
            truncated = source.truncated;
            participants.putAll(source.participants);
        }

        public Map<UUID, Participant> getParticipants() {
            return Collections.unmodifiableMap(participants);
        }

        public boolean attacking(Faction faction) {
            return attackerId.equals(identity(faction));
        }

        public boolean defending(Faction faction) {
            return defenderId.equals(identity(faction));
        }

        private boolean matches(Faction from, Faction to) {
            return from != null && to != null && attacking(from) && defending(to);
        }

        private void credit(UUID id, boolean attack, int hit, int kill, int death, int limit) {
            if (id == null) return;
            Participant old = participants.get(id);
            if (old == null) {
                if (participants.size() >= limit) {
                    truncated = true;
                    return;
                }
                old = new Participant(attack, 0, 0, 0);
            }
            // A player changing sides cannot transfer credit to the other roster.
            if (old.attacker != attack) return;
            participants.put(id, new Participant(attack, old.hits + hit, old.kills + kill, old.deaths + death));
        }

        private boolean valid(boolean finished) {
            if (!text(attackerId) || !text(defenderId) || attackerId.equals(defenderId)
                    || !text(attacker) || !text(defender) || started <= 0 || ended < 0 || finished != (ended > 0)
                    || (finished && ended < started) || !time(lastHit) || !time(lastKill) || !time(breach)
                    || opening < -1 || closing < -1 || hits < 0 || attackerKills < 0 || defenderKills < 0
                    || participants == null || participants.size() > 250 || participants.containsKey(null)) return false;
            for (Participant member : participants.values()) {
                if (member == null || member.hits < 0 || member.kills < 0 || member.deaths < 0) return false;
            }
            if (!finished) return "active".equals(result);
            if (breach != 0) return "breached".equals(result);
            return "pressure".equals(result) || "unconfirmed".equals(result);
        }

        private boolean time(long time) {
            return time == 0 || (time >= started && (ended == 0 || time <= ended));
        }

        private static boolean text(String value) {
            return value != null && !value.isEmpty() && value.length() <= 256;
        }
    }

    private static String identity(Faction faction) {
        return faction.getId() + ":" + faction.getFoundedDate();
    }

    public static void recordKill(FPlayer killer, FPlayer victim, Location location) {
        RaidSettings rules = AtlasConfig.getInstance().getRaid();
        if (!rules.isReportsEnabled() || !rules.isReportPvp() || killer == null || victim == null) return;
        Faction team = killer.getFaction();
        Faction enemy = victim.getFaction();
        if (team == enemy || team.isSystemFaction() || enemy.isSystemFaction()) return;
        FLocation chunk = new FLocation(location);
        Faction defender = Board.getInstance().getFactionAt(chunk);
        if (!(defender instanceof MemoryFaction) || (defender != team && defender != enemy)
                || !defender.isInsideBaseRegion(chunk)) return;
        boolean attack = team != defender;
        Faction from = attack ? team : enemy;
        synchronized (Factions.getInstance()) {
            long now = GameTime.millis();
            if (!RaidTimer.forPair(rules, from, defender, now).isPresent()) return;
            ((MemoryFaction) defender).getRaidReports().kill(from, defender, UUID.fromString(killer.getId()),
                    UUID.fromString(victim.getId()), attack, now, rules.getParticipantLimit());
        }
    }

    public static Report complete(Faction from, MemoryFaction to, long now, RaidSettings rules) {
        FactionValue value = AtlasConfig.getInstance().getFactionTop().isEnabled() ? ValueData.get(to.getId()) : null;
        boolean verified = value != null && value.isVerified();
        Report report = to.getRaidReports().finish(from, to, now, verified ? value.getLastCheckTimeStamp() : 0,
                verified ? value.getLastCheckValue() : -1, rules);
        if (report != null && from instanceof MemoryFaction) {
            ((MemoryFaction) from).getRaidReports().retain(report, rules.getReportLimit());
        }
        return report;
    }

    public static void notifyBoth(Faction from, Faction to, GatewayEvent event, String result) {
        String detail = from.getTag() + " vs " + to.getTag() + " " + result;
        GatewayBridge.publish(from, event, "", detail);
        GatewayBridge.publish(to, event, "", detail);
    }

    public static List<Report> activeFor(MemoryFaction faction) {
        List<Report> result = new ArrayList<>(2);
        Report defense = faction.getRaidReports().current(faction.getRaider(), faction);
        if (defense != null) result.add(defense);
        Faction target = faction.getRaiding();
        if (target instanceof MemoryFaction) {
            Report attack = ((MemoryFaction) target).getRaidReports().current(faction, target);
            if (attack != null) result.add(attack);
        }
        return result;
    }

    public synchronized void start(Faction from, Faction to, long time, long opening) {
        active = new Report();
        active.attackerId = identity(from);
        active.defenderId = identity(to);
        active.attacker = from.getTag();
        active.defender = to.getTag();
        active.started = time;
        active.opening = Math.max(-1L, opening);
    }

    public synchronized void hit(Faction from, Faction to, UUID member, long now, int limit) {
        if (active == null || !active.matches(from, to)) return;
        active.hits++;
        active.lastHit = Math.max(Math.max(now, active.started), active.lastHit);
        active.credit(member, true, 1, 0, 0, limit);
    }

    public synchronized void kill(Faction from, Faction to, UUID killer, UUID victim, boolean attack, long now, int limit) {
        if (active == null || !active.matches(from, to)) return;
        if (attack) active.attackerKills++;
        else active.defenderKills++;
        active.lastKill = Math.max(Math.max(now, active.started), active.lastKill);
        active.credit(killer, attack, 0, 1, 0, limit);
        active.credit(victim, !attack, 0, 0, 1, limit);
    }

    public synchronized boolean confirm(Faction from, Faction to, long now) {
        if (active == null || !active.matches(from, to) || active.breach != 0) return false;
        active.breach = Math.max(active.started, now);
        return true;
    }

    public synchronized Report finish(Faction from, Faction to, long now, long scan, long closing, RaidSettings rules) {
        Report report = active;
        active = null;
        if (report == null || !rules.isReportsEnabled() || !report.matches(from, to)) return null;
        report.ended = Math.max(Math.max(report.started, now),
                Math.max(report.breach, Math.max(report.lastHit, report.lastKill)));
        if (scan > report.started && scan <= now && closing >= 0) report.closing = closing;
        boolean pressure = rules.getPressureHits() > 0 && report.hits >= rules.getPressureHits();
        report.result = report.breach != 0 ? "breached" : pressure ? "pressure" : "unconfirmed";
        retain(report, rules.getReportLimit());
        return report;
    }

    private synchronized void retain(Report report, int limit) {
        history.add(0, report);
        if (history.size() > limit) history.subList(limit, history.size()).clear();
    }

    public synchronized Report current(Faction from, Faction to) {
        return active != null && active.matches(from, to) ? new Report(active) : null;
    }

    public synchronized List<Report> recent(int limit) {
        return new ArrayList<>(history.subList(0, Math.min(history.size(), limit)));
    }

    public synchronized RaidReports copy() {
        RaidReports copy = new RaidReports();
        if (active != null) copy.active = new Report(active);
        copy.history.addAll(history);
        return copy;
    }

    public synchronized boolean isEmpty() {
        return active == null && history.isEmpty();
    }

    public boolean isValid() {
        if (history == null || history.size() > 100 || (active != null && !active.valid(false))) return false;
        for (Report report : history) if (report == null || !report.valid(true)) return false;
        return true;
    }
}
