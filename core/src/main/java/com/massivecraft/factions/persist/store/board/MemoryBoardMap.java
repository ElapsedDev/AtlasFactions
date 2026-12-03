package com.massivecraft.factions.persist.store.board;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.massivecraft.factions.FLocation;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class MemoryBoardMap extends HashMap<FLocation, String> {

    private static final long serialVersionUID = -6689617828610585368L;

    private final Multimap<String, FLocation> factionToLandMap = HashMultimap.create();

    @Override
    public String put(FLocation floc, String factionId) {
        String previousValue = super.put(floc, factionId);
        if (previousValue != null) {
            factionToLandMap.remove(previousValue, floc);
        }

        factionToLandMap.put(factionId, floc);
        return previousValue;
    }

    @Override
    public void putAll(Map<? extends FLocation, ? extends String> claims) {
        for (Map.Entry<? extends FLocation, ? extends String> claim : claims.entrySet()) {
            put(claim.getKey(), claim.getValue());
        }
    }

    @Override
    public String remove(Object key) {
        String result = super.remove(key);
        if (result != null) {
            FLocation floc = (FLocation) key;
            factionToLandMap.remove(result, floc);
        }

        return result;
    }

    @Override
    public void clear() {
        super.clear();
        factionToLandMap.clear();
    }

    public int getOwnedLandCount(String factionId) {
        return factionToLandMap.get(factionId).size();
    }

    public int getOwnedLandCount(String factionId, String worldName) {
        int count = 0;

        for (FLocation flocation : factionToLandMap.get(factionId)) {
            if (flocation.getWorldName().equals(worldName)) count++;
        }

        return count;
    }

    public Set<FLocation> getOwnedLand(String factionId) {
        Set<FLocation> claims = new HashSet<>();

        for (FLocation flocation : factionToLandMap.get(factionId)) {
            claims.add(new FLocation(
                    flocation.getWorldName(),
                    (int) flocation.getX(),
                    (int) flocation.getZ(),
                    flocation.getTimestamp()
            ));
        }

        return claims;
    }

    public void removeFaction(String factionId) {
        Collection<FLocation> flocations = factionToLandMap.removeAll(factionId);
        for (FLocation floc : flocations) {
            super.remove(floc);
        }
    }
}
