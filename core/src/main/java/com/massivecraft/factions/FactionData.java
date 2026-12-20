package com.massivecraft.factions;

import com.massivecraft.factions.persist.MemoryData;
import com.massivecraft.factions.persist.store.backend.StorageBackend;
import com.massivecraft.factions.persist.store.misc.MiscDataStore;
import com.massivecraft.factions.structure.FactionTagReserve;
import lombok.Getter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public abstract class FactionData {

    @Getter
    private static FactionData instance;

    public static void initialize() {

        if (instance != null) {
            throw new IllegalStateException("FactionData has already been initialized!");
        }

        StorageBackend backend = FactionsPlugin.getInstance().getBackend();

        if (backend == null) {
            throw new IllegalStateException("StorageBackend is not initialized in FactionsPlugin!");
        }

        MiscDataStore store = backend.createMiscDataStore();

        instance = new MemoryData(store);
        instance.load();
    }

    public static void shutdown(boolean sync) {

        FactionData active = instance;
        if (active == null) return;

        instance = null;
        active.save(sync);
    }

    public abstract Map<String, Long> getHomes(UUID uuid);
    public abstract void addHome(UUID uuid, String homeName, long timestamp);
    public abstract boolean hasHome(UUID uuid, String homeName);

    public abstract List<FactionTagReserve> getReversedTags();

    public FactionTagReserve getTagReservation(String tag) {
        for (FactionTagReserve reservation : getReversedTags()) {
            if (tag.equalsIgnoreCase(reservation.getFaction())) return reservation;
        }
        return null;
    }

    public abstract boolean isTagReversed(String tag);
    public abstract void addReversedTag(FactionTagReserve reserve);
    public abstract void removeReversedTag(String tag);
    public abstract void removeReversedTag(FactionTagReserve reserve);
    public abstract void clearReversedTags();

    public abstract void save();
    public abstract void load();
    public abstract void save(boolean async);

}
