package com.massivecraft.factions;

import com.massivecraft.factions.persist.MemoryBoard;
import com.massivecraft.factions.persist.store.backend.StorageBackend;
import com.massivecraft.factions.persist.store.board.BoardStore;
import com.massivecraft.factions.structure.RaidClaim;
import lombok.Getter;
import com.massivecraft.factions.message.AtlasMessage;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Set;


public abstract class Board {

    @Getter
    protected static Board instance;

    public static void initialize() {

        if (instance != null) {
            throw new IllegalStateException("FactionData has already been initialized!");
        }

        StorageBackend backend = FactionsPlugin.getInstance().getBackend();

        if (backend == null) {
            throw new IllegalStateException("StorageBackend is not initialized in FactionsPlugin!");
        }

        BoardStore store = backend.createBoardStore();

        instance = new MemoryBoard(store);
        instance.load();
    }

    public static void shutdown(boolean sync) {

        Board active = instance;
        if (active == null) return;

        instance = null;
        active.save(sync);
    }

    //----------------------------------------------//
    // Get and Set
    //----------------------------------------------//
    public abstract String getIdAt(FLocation flocation);

    public abstract Faction getFactionAt(FLocation flocation);

    public abstract void setIdAt(String id, FLocation flocation);

    public abstract void setFactionAt(Faction faction, FLocation flocation);

    public abstract void removeAt(FLocation flocation);

    public abstract Set<FLocation> getAllClaims(String factionId);

    public abstract Set<FLocation> getAllClaims(Faction faction);

    //----------------------------------------------//
    // Raid Claims
    //----------------------------------------------//

    public abstract RaidClaim getRaidClaim(FLocation flocation);

    public abstract boolean isRaidClaim(FLocation flocation);

    public abstract void setRaidClaim(FLocation flocation, RaidClaim raidClaim);

    public abstract void removeRaidClaim(FLocation flocation);

    public abstract Set<FLocation> getRaidClaims(String factionId);

    public abstract Set<FLocation> getRaidClaims(Faction faction);

    public abstract int removeExpiredRaidClaims(long currentTime);

    // not to be confused with claims, ownership referring to further member-specific ownership of a claim
    public abstract void clearOwnershipAt(FLocation flocation);

    public abstract void unclaimAll(String factionId);

    public abstract void unclaimAllInWorld(String factionId, World world);

    // Is this coord NOT completely surrounded by coords claimed by the same faction?
    // Simpler: Is there any nearby coord with a faction other than the faction here?
    public abstract boolean isBorderLocation(FLocation flocation);

    // Is this coord connected to any coord claimed by the specified faction?
    public abstract boolean isConnectedLocation(FLocation flocation, Faction faction);

    public abstract boolean hasFactionWithin(FLocation flocation, Faction faction, int radius);

    //----------------------------------------------//
    // Cleaner. Remove orphaned foreign keys
    //----------------------------------------------//

    public abstract void clean();

    //----------------------------------------------//
    // Coord count
    //----------------------------------------------//

    public abstract int getFactionCoordCount(String factionId);

    public abstract int getFactionCoordCount(Faction faction);

    public abstract int getFactionCoordCountInWorld(Faction faction, String worldName);

    //----------------------------------------------//
    // Map generation
    //----------------------------------------------//

    /*
     * The map is relative to a coord and a faction north is in the direction of decreasing x east is in the direction
     * of decreasing z
     */
    public abstract ArrayList<AtlasMessage> getMap(FPlayer fPlayer, FLocation flocation, double inDegrees);

    public abstract void save();

    public abstract void save(boolean sync);

    public abstract boolean load();
}
