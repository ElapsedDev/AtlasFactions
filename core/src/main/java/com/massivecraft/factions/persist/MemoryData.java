package com.massivecraft.factions.persist;

import com.massivecraft.factions.FactionData;
import com.massivecraft.factions.persist.store.misc.MiscDataState;
import com.massivecraft.factions.persist.store.misc.MiscDataStore;
import com.massivecraft.factions.structure.FactionTagReserve;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MemoryData extends FactionData {

    private final MiscDataStore store;
    private MiscDataState state = new MiscDataState();

    public MemoryData(MiscDataStore store) {
        this.store = store;
        load();
    }

    public void load() {
        MiscDataState loaded = store.load();
        state = (loaded != null) ? loaded : new MiscDataState();
    }

    public void save(boolean sync) {
        store.save(state, sync);
    }

    @Override
    public void save() {
        save(false);
    }

    @Override
    public Map<String, Long> getHomes(UUID uuid) {
        Map<String, Long> homes = state.homes.get(uuid);
        return homes == null ? java.util.Collections.<String, Long>emptyMap() : homes;
    }

    @Override
    public void addHome(UUID uuid, String homeName, long timestamp) {
        state.homes.computeIfAbsent(uuid, k -> new java.util.HashMap<>()).put(homeName, timestamp);
    }

    @Override
    public boolean hasHome(UUID uuid, String homeName) {
        Map<String, Long> homes = state.homes.get(uuid);
        return homes != null && homes.containsKey(homeName);
    }

    @Override
    public List<FactionTagReserve> getReversedTags() {
        return java.util.Collections.unmodifiableList(new java.util.ArrayList<>(state.reservedTags));
    }

    @Override
    public boolean isTagReversed(String tag) {

        for (FactionTagReserve reservedTag : state.reservedTags) {
            if (reservedTag.getFaction().equalsIgnoreCase(tag)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void addReversedTag(FactionTagReserve reserve) {
        state.reservedTags.add(reserve);
    }

    @Override
    public void removeReversedTag(String tag) {
        state.reservedTags.removeIf(reservedTag -> reservedTag.getFaction().equalsIgnoreCase(tag));
    }

    @Override
    public void removeReversedTag(FactionTagReserve reserve) {
        state.reservedTags.remove(reserve);
    }

    @Override
    public void clearReversedTags() {
        state.reservedTags.clear();
    }
}
