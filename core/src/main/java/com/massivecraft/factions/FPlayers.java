package com.massivecraft.factions;

import com.massivecraft.factions.persist.MemoryFPlayers;
import com.massivecraft.factions.persist.MemoryFactions;
import com.massivecraft.factions.persist.store.fplayers.FPlayersStore;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Objects;

public abstract class FPlayers {

    protected static FPlayers instance;

    public static FPlayers getInstance() {

        if (instance == null) {
            throw new IllegalStateException("FPlayers is not initialized or has already shut down.");
        }

        return instance;
    }

    public static void initialize() {

        if (instance != null) {
            throw new IllegalStateException("FPlayers has already been initialized.");
        }


        throw new IllegalStateException("FPlayers must be initialized by the platform storage bootstrap.");
    }

    static void initialize(FPlayersStore store) {

        if (instance != null) {
            throw new IllegalStateException("FPlayers has already been initialized.");
        }

        MemoryFactions factions = Factions.instance instanceof MemoryFactions ? (MemoryFactions) Factions.instance : null;
        instance = new MemoryFPlayers(Objects.requireNonNull(store, "store"), factions);
    }

    public static void shutdown(boolean sync) {

        FPlayers active = instance;
        if (active == null) return;

        instance = null;
        active.save(sync);
    }

    public abstract void clean();

    public abstract Collection<FPlayer> getOnlinePlayers();

    public abstract FPlayer getByPlayer(Player player);

    public abstract Collection<FPlayer> getAllFPlayers();

    public abstract void save();

    public abstract void save(boolean sync);

    public abstract FPlayer getByOfflinePlayer(OfflinePlayer player);

    public abstract FPlayer getById(String string);

    public abstract void load();

    public abstract void remove(String id);
}
