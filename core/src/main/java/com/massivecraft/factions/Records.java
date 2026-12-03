package com.massivecraft.factions;

import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionActionRecord;
import com.massivecraft.factions.modules.records.FactionRecords;
import com.massivecraft.factions.persist.MemoryRecords;
import com.massivecraft.factions.persist.store.backend.StorageBackend;
import com.massivecraft.factions.persist.store.records.FactionRecordsStore;
import lombok.Getter;

import java.util.List;

public abstract class Records {

    @Getter
    protected static Records instance;

    public static void initialize() {

        if (instance != null) {
            throw new IllegalStateException("FactionData has already been initialized!");
        }

        StorageBackend backend = FactionsPlugin.getInstance().getBackend();

        if (backend == null) {
            throw new IllegalStateException("StorageBackend is not initialized in FactionsPlugin!");
        }

         FactionRecordsStore store = backend.createRecordsStore();

        instance = new MemoryRecords(store);
        instance.load();
    }

    public static void shutdown(boolean sync) {

        Records active = instance;
        if (active == null) return;

        instance = null;
        active.save(sync);
    }

    public abstract void setupRecords(Faction faction);
    public abstract void clearRecords(Faction faction);
    public abstract void addRecord(Faction faction, FactionAction type, FactionActionRecord record);
    public abstract List<FactionActionRecord> getRecords(Faction faction, FactionAction type);
    public abstract FactionRecords getAllRecords(Faction faction);

    public abstract void save();

    public abstract void save(boolean sync);

    public abstract void load();

}
