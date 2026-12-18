package com.massivecraft.factions.modules.coordination;

import com.massivecraft.factions.structure.Permission;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Coordination {

    private final List<Alert> history = new ArrayList<>();
    private final Map<Permission, Map<UUID, Long>> cooldowns = new EnumMap<>(Permission.class);
    private Waypoint rally;
    private Waypoint ping;

    public synchronized List<Alert> history(int limit) {
        return new ArrayList<>(history.subList(0, Math.min(history.size(), limit)));
    }

    public synchronized void record(Alert alert, int limit) {
        if (!alert.isValid()) throw new IllegalArgumentException("Invalid faction alert");
        history.add(0, alert);
        if (history.size() > limit) history.subList(limit, history.size()).clear();
    }

    public synchronized void restore(List<Alert> saved) {
        if (saved.size() > Alert.MAX_HISTORY || saved.stream().anyMatch(alert -> alert == null || !alert.isValid())) {
            throw new IllegalArgumentException("Invalid faction alert history");
        }
        history.clear();
        history.addAll(saved);
    }

    public synchronized long claim(Permission action, UUID actor, long cooldown, long now) {
        Map<UUID, Long> deadlines = cooldowns.computeIfAbsent(action, ignored -> new HashMap<>());
        long remaining = deadlines.getOrDefault(actor, 0L) - now;
        if (remaining > 0) return remaining;
        deadlines.values().removeIf(deadline -> deadline <= now);
        if (cooldown > 0) deadlines.put(actor, now + cooldown);
        return 0;
    }

    public synchronized void setRally(Waypoint rally) {
        this.rally = rally;
    }

    public synchronized void setPing(Waypoint ping) {
        this.ping = ping;
    }

    public synchronized Waypoint rally(long now) {
        if (rally != null && rally.getExpiresAt() <= now) rally = null;
        return rally;
    }

    public synchronized Waypoint ping(long now) {
        if (ping != null && ping.getExpiresAt() <= now) ping = null;
        return ping;
    }
}
