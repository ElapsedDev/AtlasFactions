package com.massivecraft.factions;

import com.massivecraft.factions.persist.MemoryFactions;
import com.massivecraft.factions.persist.store.factions.FactionsStore;

import java.util.ArrayList;
import java.util.Objects;
import java.util.Set;

public abstract class Factions {

    protected static Factions instance;

    public static Factions getInstance() {

        if (instance == null) {
            throw new IllegalStateException("Factions is not initialized or has already shut down.");
        }

        return instance;
    }

    public static void initialize() {

        if (instance != null) {
            throw new IllegalStateException("Factions has already been initialized.");
        }


        throw new IllegalStateException("Factions must be initialized by the platform storage bootstrap.");
    }

    static void initialize(FactionsStore store) {

        if (instance != null) {
            throw new IllegalStateException("Factions has already been initialized.");
        }

        instance = new MemoryFactions(Objects.requireNonNull(store, "store"));
    }

    public static void shutdown(boolean sync) {

        Factions active = instance;
        if (active == null) return;

        instance = null;
        active.save(sync);
    }

    public abstract Faction getFactionById(String id);

    public abstract Faction getByTag(String str);

    public abstract Faction getBestTagMatch(String start);

    public abstract boolean isTagTaken(String str);

    public abstract boolean isValidFactionId(String id);

    public abstract Faction createFaction();

    public abstract void removeFaction(String id);

    public abstract Set<String> getFactionTags();

    public abstract ArrayList<Faction> getAllFactions();

    public abstract Faction getNone();

    public abstract Faction getWilderness();

    public abstract Faction getSafeZone();

    public abstract Faction getWarZone();

    public abstract void save();

    public abstract void save(boolean sync);

    public abstract void load();
}
