package com.massivecraft.factions.databases;

import com.massivecraft.factions.spi.TaskScheduler;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Cache {

    private static Cache instance;

    @Getter
    @Setter
    private volatile boolean factionTopUpdating;

    private final Map<UUID, StuckTeleport> factionStuck = new ConcurrentHashMap<>();

    private Cache() {}

    public static Cache getInstance() {
        Cache current = instance;

        if (current == null) {
            throw new IllegalStateException("Cache is not initialized or has already shut down.");
        }

        return current;
    }

    public static void initialize() {
        if (instance != null) throw new IllegalStateException("Cache has already been initialized.");
        instance = new Cache();
    }

    public static void shutdown() {
        Cache current = instance;
        instance = null;

        if (current != null) current.clearAll();
    }

    public boolean hasFactionStuck(UUID playerId) {
        return factionStuck.containsKey(playerId);
    }

    public Long getFactionStuckExpiration(UUID playerId) {
        StuckTeleport teleport = factionStuck.get(playerId);
        return teleport == null ? null : teleport.expiresAt;
    }

    public void trackFactionStuck(UUID playerId, TaskScheduler.TaskHandle task, long expiresAt) {
        if (playerId == null) throw new NullPointerException("playerId");
        if (task == null) throw new NullPointerException("task");

        StuckTeleport previous = factionStuck.put(playerId, new StuckTeleport(task, expiresAt));
        if (previous != null) previous.task.cancel();
    }

    public boolean clearFactionStuck(UUID playerId) {
        StuckTeleport teleport = factionStuck.remove(playerId);
        if (teleport == null) return false;

        teleport.task.cancel();
        return true;
    }

    public void clearAll() {
        for (StuckTeleport teleport : factionStuck.values()) {
            teleport.task.cancel();
        }

        factionStuck.clear();
    }

    private static final class StuckTeleport {

        private final TaskScheduler.TaskHandle task;
        private final long expiresAt;

        private StuckTeleport(TaskScheduler.TaskHandle task, long expiresAt) {
            this.task = task;
            this.expiresAt = expiresAt;
        }
    }
}
