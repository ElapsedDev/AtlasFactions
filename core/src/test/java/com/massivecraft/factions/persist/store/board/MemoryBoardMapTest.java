package com.massivecraft.factions.persist.store.board;

import com.massivecraft.factions.FLocation;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemoryBoardMapTest {

    @Test
    void replacementMovesTheClaimBetweenFactionIndexes() {
        MemoryBoardMap board = new MemoryBoardMap();
        FLocation first = new FLocation("world", 1, 2);
        FLocation second = new FLocation("world", 3, 4);

        board.put(first, "10");
        board.put(second, "10");
        board.put(first, "11");

        assertEquals(1, board.getOwnedLandCount("10"));
        assertEquals(1, board.getOwnedLandCount("11"));
        assertFalse(board.getOwnedLand("10").contains(first));
        assertTrue(board.getOwnedLand("11").contains(first));
    }

    @Test
    void returnedClaimsCannotChangeTheStoredIndex() {
        MemoryBoardMap board = new MemoryBoardMap();
        FLocation stored = new FLocation("world", 1, 2);
        board.put(stored, "10");

        Set<FLocation> returned = board.getOwnedLand("10");
        FLocation detached = returned.iterator().next();
        detached.setX(50);
        returned.clear();

        assertEquals(1, board.getOwnedLandCount("10"));
        assertEquals("10", board.get(new FLocation("world", 1, 2)));
        assertTrue(board.getOwnedLand("10").contains(stored));
    }

    @Test
    void removalFactionRemovalAndClearUpdateBothDirections() {
        MemoryBoardMap board = new MemoryBoardMap();
        FLocation first = new FLocation("world", 1, 2);
        FLocation second = new FLocation("world_nether", 1, 2);
        FLocation third = new FLocation("world", 5, 6);

        board.put(first, "10");
        board.put(second, "10");
        board.put(third, "11");

        board.remove(first);
        assertEquals(1, board.getOwnedLandCount("10"));

        board.removeFaction("10");
        assertEquals(0, board.getOwnedLandCount("10"));
        assertFalse(board.containsKey(second));
        assertTrue(board.containsKey(third));

        board.clear();
        assertEquals(0, board.getOwnedLandCount("11"));
        assertTrue(board.isEmpty());
    }

    @Test
    void bulkInsertionAndWorldCountsUseTheReverseIndex() {
        MemoryBoardMap board = new MemoryBoardMap();
        Map<FLocation, String> claims = new HashMap<>();
        claims.put(new FLocation("world", 1, 2), "10");
        claims.put(new FLocation("world", 3, 4), "10");
        claims.put(new FLocation("world_nether", 1, 2), "10");

        board.putAll(claims);

        assertEquals(3, board.getOwnedLandCount("10"));
        assertEquals(2, board.getOwnedLandCount("10", "world"));
        assertEquals(1, board.getOwnedLandCount("10", "world_nether"));
        assertEquals(0, board.getOwnedLandCount("10", "world_the_end"));
    }
}
