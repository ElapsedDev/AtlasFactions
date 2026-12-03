package com.massivecraft.factions.elapsed.objects;

import lombok.Getter;
import com.massivecraft.factions.relation.Relation;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CachedPlayers {

    @Getter
    private final Map<UUID, Relation> players;

    public CachedPlayers(Map<UUID, Relation> players) {
        this.players = Collections.unmodifiableMap(new HashMap<>(players));
    }

}
