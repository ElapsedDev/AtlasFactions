package com.massivecraft.factions.persist;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionBankAction;
import com.massivecraft.factions.modules.records.FactionActionRecord;
import com.massivecraft.factions.modules.records.FactionRecords;
import com.massivecraft.factions.persist.store.records.FactionRecordsStore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MemoryRecords extends Records {

    private final FactionRecordsStore store;
    private final Map<String, FactionRecords> records = new ConcurrentHashMap<>();

    public MemoryRecords(FactionRecordsStore store) {
        this.store = store;
        load();
    }

    @Override
    public void load() {

        Map<String, FactionRecords> loaded = store.load();
        records.clear();

        if (loaded != null) records.putAll(loaded);
    }

    @Override
    public void save(boolean sync) {
        Map<String, FactionRecords> snapshot = new HashMap<>();
        records.forEach((id, log) -> snapshot.put(id, log.snapshot()));
        store.save(snapshot, sync);
    }

    @Override
    public void save() {
        save(true);
    }

    @Override
    public void setupRecords(Faction faction) {
        records.computeIfAbsent(faction.getId(), k -> new FactionRecords());
    }

    @Override
    public void clearRecords(Faction faction) {
        records.remove(faction.getId());
    }

    @Override
    public List<FactionActionRecord> getRecords(Faction faction, FactionAction type) {
        return records
                .computeIfAbsent(faction.getId(), k -> new FactionRecords())
                .getActions(type);
    }

    @Override
    public FactionRecords getAllRecords(Faction faction) {
        return records.computeIfAbsent(faction.getId(), k -> new FactionRecords());
    }

    @Override
    public void addRecord(Faction faction, FactionAction type, FactionActionRecord record) {
        records
                .computeIfAbsent(faction.getId(), k -> new FactionRecords())
                .addAction(type, record);
        if (type == FactionAction.BANK && record instanceof FactionBankAction) {
            MemberActivity.bank(faction, (FactionBankAction) record);
        }
    }

}
