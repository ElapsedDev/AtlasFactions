package com.massivecraft.factions.persist.store.fplayers;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.persist.store.Store;

import java.util.Map;

/**
 * Storage-agnostic FPlayers store.
 *
 * - MemoryFPlayers keeps the runtime map of FPlayer
 * - The store loads/saves that map from JSON / SQL / Redis, etc.
 */
public interface FPlayersStore extends Store<Map<String, FPlayer>> {

    /**
     * Store-owned creation so MemoryFPlayers never hard-codes JSON/SQL classes.
     */
    FPlayer create(String id);
}
