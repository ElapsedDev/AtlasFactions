package com.massivecraft.factions.databases;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.structure.FactionValue;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ValueData {

    private static final transient ValueData i = new ValueData();

    private static ConcurrentHashMap<String, FactionValue> values = new ConcurrentHashMap<>();
    private static ConcurrentHashMap<Integer, String> positions = new ConcurrentHashMap<>();

    public static synchronized void load() {
        FactionsPlugin.getInstance().getPersist().loadOrSaveDefault(i, ValueData.class, "value");
        normalize();
    }

    public static synchronized void save() {
        save(true);
    }

    public static synchronized void save(boolean sync) {
        FactionsPlugin.getInstance().getPersist().save(i, "value", sync);
    }

    public static FactionValue get(String factionId) {
        return values.get(factionId);
    }

    public static void put(String factionId, FactionValue value) {
        if (factionId == null || value == null) return;

        values.put(factionId, value);
    }

    public static FactionValue remove(String factionId) {
        return values.remove(factionId);
    }

    public static boolean contains(String factionId) {
        return values.containsKey(factionId);
    }

    public static int size() {
        return values.size();
    }

    public static boolean isEmpty() {
        return values.isEmpty();
    }

    public static Map<String, FactionValue> snapshot() {
        return new HashMap<>(values);
    }

    public static void invalidateMeasurements() {
        for (FactionValue value : values.values()) value.setScanIncomplete(true);
    }

    public static synchronized void replacePositions(Map<Integer, String> current) {
        positions = new ConcurrentHashMap<>(current);
    }

    public static synchronized String getPosition(int position) {
        return positions.get(position);
    }

    public static synchronized void setPosition(int position, String factionTag) {
        if (factionTag == null) {
            positions.remove(position);
        } else {
            positions.put(position, factionTag);
        }
    }

    private static void normalize() {
        values = values == null ? new ConcurrentHashMap<>() : new ConcurrentHashMap<>(values);
        positions = positions == null ? new ConcurrentHashMap<>() : new ConcurrentHashMap<>(positions);

        for (FactionValue value : values.values()) {
            if (value == null) continue;
            value.normalize();
            // The previous process may have stopped during a scan. Reverify before awarding a standing.
            value.setScanIncomplete(true);
        }
    }

}
