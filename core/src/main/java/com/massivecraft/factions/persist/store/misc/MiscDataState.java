package com.massivecraft.factions.persist.store.misc;

import com.google.gson.JsonObject;
import com.massivecraft.factions.structure.FactionTagReserve;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MiscDataState {

    public JsonObject featureData = new JsonObject();

    public Map<UUID, Map<String, Long>> homes = new HashMap<>();

    public Set<FactionTagReserve> reservedTags = new HashSet<>();

    void normalizeAfterLoad() {
        if (featureData == null) featureData = new JsonObject();
        if (homes == null) homes = new HashMap<>();
        if (reservedTags == null) reservedTags = new HashSet<>();
    }

}
