package com.massivecraft.factions.persist.store.factions;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.persist.store.Store;

import java.util.HashMap;
import java.util.Map;

public interface FactionsStore extends Store<Map<String, Faction>> {

    /**
     * Store-owned creation so runtime never hard-codes JSON/SQL classes.
     */
    Faction create(String id);

    /** Stores with cross-faction state can capture it under the registry's gameplay lock. */
    default void saveLive(Factions registry, boolean sync) {
        Map<String, Faction> data = new HashMap<>();
        for (Faction faction : registry.getAllFactions()) data.put(faction.getId(), faction);
        save(data, sync);
    }
}
