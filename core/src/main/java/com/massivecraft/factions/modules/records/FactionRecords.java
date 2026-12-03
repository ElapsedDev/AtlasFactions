package com.massivecraft.factions.modules.records;


import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;

public class FactionRecords {

    private EnumMap<FactionAction, List<FactionActionRecord>> actions = new EnumMap<>(FactionAction.class);

    public void normalizeAfterLoad() {
        if (actions == null) actions = new EnumMap<>(FactionAction.class);
    }

    public void addAction(FactionAction action, FactionActionRecord record) {
        actions.computeIfAbsent(action, a -> new ArrayList<>()).add(record);
    }

    public List<FactionActionRecord> getActions(FactionAction action) {
        return actions.getOrDefault(action, Collections.emptyList());
    }

    public EnumMap<FactionAction, List<FactionActionRecord>> getAllActions() {
        return actions;
    }

    public List<FactionActionRecord> getSorted(FactionAction action) {
        List<FactionActionRecord> list = new ArrayList<>(getActions(action));
        list.sort(Comparator.comparingLong(FactionActionRecord::getTimestamp));
        return list;
    }

    public List<FactionActionRecord> getSince(FactionAction action, long since) {
        List<FactionActionRecord> list = getActions(action);
        if (list.isEmpty()) return java.util.Collections.emptyList();

        List<FactionActionRecord> out = new ArrayList<>();
        for (FactionActionRecord r : list) {
            if (r.getTimestamp() >= since) out.add(r);
        }
        return out;
    }

}
