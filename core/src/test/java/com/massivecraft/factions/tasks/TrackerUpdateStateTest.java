package com.massivecraft.factions.tasks;

import com.massivecraft.factions.elapsed.objects.CachedPlayers;
import com.massivecraft.factions.relation.Relation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class TrackerUpdateStateTest {

    @AfterEach
    void tearDown() {
        TrackerUpdate.clearAll();
    }

    @Test
    void focusUsesNamedOperations() {
        String factionId = UUID.randomUUID().toString();
        UUID playerId = UUID.randomUUID();

        TrackerUpdate.focus(factionId, playerId);
        assertEquals(playerId, TrackerUpdate.getFocusedPlayer(factionId));

        TrackerUpdate.unfocus(factionId);
        assertNull(TrackerUpdate.getFocusedPlayer(factionId));
    }

    @Test
    void trackingUsesNamedOperations() {
        UUID playerId = UUID.randomUUID();
        CachedPlayers cachedPlayers = new CachedPlayers(
                Collections.singletonMap(UUID.randomUUID(), Relation.MEMBER)
        );

        TrackerUpdate.track(playerId, cachedPlayers);
        assertSame(cachedPlayers, TrackerUpdate.getTrackedPlayers(playerId));

        TrackerUpdate.untrack(playerId);
        assertNull(TrackerUpdate.getTrackedPlayers(playerId));
    }

    @Test
    void playerCleanupRemovesTrackingAndFocusTarget() {
        String factionId = UUID.randomUUID().toString();
        UUID playerId = UUID.randomUUID();

        TrackerUpdate.focus(factionId, playerId);
        TrackerUpdate.track(playerId, new CachedPlayers(Collections.emptyMap()));

        TrackerUpdate.clearPlayer(playerId);

        assertNull(TrackerUpdate.getFocusedPlayer(factionId));
        assertNull(TrackerUpdate.getTrackedPlayers(playerId));
        assertEquals(0, TrackerUpdate.getFocusedFactionCount());
        assertEquals(0, TrackerUpdate.getTrackedPlayerCount());
    }
}
