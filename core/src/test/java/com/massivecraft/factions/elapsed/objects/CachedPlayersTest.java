package com.massivecraft.factions.elapsed.objects;

import com.massivecraft.factions.relation.Relation;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CachedPlayersTest {

    @Test
    void publishesDetachedImmutableRelationSnapshot() {
        UUID playerId = UUID.randomUUID();
        Map<UUID, Relation> source = new HashMap<>();
        source.put(playerId, Relation.ALLY);

        CachedPlayers cachedPlayers = new CachedPlayers(source);
        source.put(playerId, Relation.ENEMY);

        assertEquals(Relation.ALLY, cachedPlayers.getPlayers().get(playerId));
        assertThrows(
                UnsupportedOperationException.class,
                () -> cachedPlayers.getPlayers().put(playerId, Relation.TRUCE)
        );
    }
}
