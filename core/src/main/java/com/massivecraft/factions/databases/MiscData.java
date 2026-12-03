package com.massivecraft.factions.databases;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.structure.FactionTagReserve;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class MiscData {

    private static final transient MiscData i = new MiscData();

    private static ConcurrentMap<UUID, Map<String, Long>> TEMP_HOMES = new ConcurrentHashMap<>();
    private static Set<FactionTagReserve> factions = ConcurrentHashMap.newKeySet();

    public static synchronized Long getHomeDetectedAt(UUID playerId, String homeName) {
        Map<String, Long> homes = TEMP_HOMES.get(playerId);
        return homes == null ? null : homes.get(homeName);
    }

    public static synchronized void markHome(UUID playerId, String homeName, long detectedAt) {
        TEMP_HOMES.computeIfAbsent(
                playerId,
                ignored -> new ConcurrentHashMap<>()
        ).put(homeName, detectedAt);
    }

    public static synchronized void removeHome(UUID playerId, String homeName) {
        Map<String, Long> homes = TEMP_HOMES.get(playerId);
        if (homes == null) return;

        homes.remove(homeName);
        if (homes.isEmpty()) TEMP_HOMES.remove(playerId, homes);
    }

    public static synchronized void clearAll() {
        TEMP_HOMES.clear();
    }

    public static synchronized void load() {
        FactionsPlugin.getInstance().getPersist().loadOrSaveDefault(i, MiscData.class, "misc");
        normalize();
    }

    public static synchronized void save() {
        save(true);
    }

    public static synchronized void save(boolean sync) {
        try {
            FactionsPlugin.getInstance().getPersist().save(i, "misc", sync);
        } finally {
            normalize();
        }
    }

    private static void normalize() {
        ConcurrentMap<UUID, Map<String, Long>> homes = new ConcurrentHashMap<>();

        if (TEMP_HOMES != null) {
            for (Map.Entry<UUID, Map<String, Long>> entry : TEMP_HOMES.entrySet()) {
                if (entry.getKey() == null || entry.getValue() == null) continue;

                homes.put(entry.getKey(), new ConcurrentHashMap<>(entry.getValue()));
            }
        }

        TEMP_HOMES = homes;

        Set<FactionTagReserve> reservedFactions = ConcurrentHashMap.newKeySet();
        if (factions != null) reservedFactions.addAll(factions);
        factions = reservedFactions;
    }

}
