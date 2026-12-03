package com.massivecraft.factions.persist;

import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.persist.store.board.BoardState;
import com.massivecraft.factions.persist.store.board.BoardStore;
import com.massivecraft.factions.structure.RaidClaim;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemoryBoardTest {

    private TestBoardStore store;
    private MemoryBoard board;

    @BeforeEach
    void setUp() {
        store = new TestBoardStore();
        store.claim("world", "4,-2", "10");
        store.claim("world", "5,-2", "10");
        store.claim("world_nether", "4,-2", "10");
        store.raidClaim("world", "4,-2", new RaidClaim("10", 100L, 1_000L));
        board = new MemoryBoard(store) {
            @Override
            public Faction getFactionAt(FLocation flocation) {
                return new TestFaction(getIdAt(flocation));
            }
        };
    }

    @Test
    void loadBuildsClaimLookupAndFactionIndex() {
        assertTrue(board.load());

        assertEquals("10", board.getIdAt(new FLocation("world", 4, -2)));
        assertEquals("0", board.getIdAt(new FLocation("world", 20, 20)));
        assertEquals(3, board.getFactionCoordCount("10"));
        assertEquals(2, board.getFactionCoordCountInWorld(new TestFaction("10"), "world"));
        assertEquals(3, board.getAllClaims("10").size());
        assertTrue(board.isRaidClaim(new FLocation("world", 4, -2)));
        assertEquals(1, board.getRaidClaims("10").size());
    }

    @Test
    void malformedAndNullClaimsAreIgnoredDuringLoad() {
        store.claim("world", "not-a-coordinate", "10");
        store.claim("world", "8,9", null);

        assertTrue(board.load());
        assertEquals(3, board.getFactionCoordCount("10"));
        assertEquals("0", board.getIdAt(new FLocation("world", 8, 9)));
    }

    @Test
    void loadFailureLeavesExistingClaimsUntouchedAndSaveUsesPortableFormat() {
        assertTrue(board.load());
        store.failLoad = true;

        assertFalse(board.load());
        assertEquals("10", board.getIdAt(new FLocation("world", 4, -2)));

        board.save(true);
        assertEquals("10", store.saved.getClaims().get("world").get("4,-2"));
        assertEquals(2, store.saved.getClaims().get("world").size());
        assertEquals(1, store.saved.getClaims().get("world_nether").size());
        assertEquals("10", store.saved.getRaidClaims().get("world").get("4,-2").getFactionId());
    }

    @Test
    void borderDetectionUsesStoredFactionIds() {
        store.claim("world", "3,-2", "10");
        store.claim("world", "4,-3", "10");
        store.claim("world", "4,-1", "10");

        assertTrue(board.load());

        FLocation center = new FLocation("world", 4, -2);
        assertFalse(board.isBorderLocation(center));

        board.setIdAt("11", new FLocation("world", 4, -1));
        assertTrue(board.isBorderLocation(center));
    }

    @Test
    void connectionDetectionAcceptsAnotherInstanceWithTheSameId() {
        assertTrue(board.load());

        assertTrue(board.isConnectedLocation(
                new FLocation("world", 6, -2),
                new TestFaction("10")
        ));
    }

    @Test
    void factionBufferIgnoresAnotherInstanceWithTheSameId() {
        assertTrue(board.load());

        FLocation center = new FLocation("world", 4, -2);
        Faction detachedFaction = new TestFaction("10");

        assertFalse(board.hasFactionWithin(center, detachedFaction, 1));

        board.setIdAt("11", new FLocation("world", 4, -1));
        assertTrue(board.hasFactionWithin(center, detachedFaction, 1));
    }

    private static final class TestBoardStore implements BoardStore {

        private final BoardState loaded = new BoardState();
        private BoardState saved = new BoardState();
        private boolean failLoad;

        void claim(String world, String coordinates, String factionId) {
            Map<String, String> claims = loaded.getClaims().computeIfAbsent(world, ignored -> new HashMap<>());
            claims.put(coordinates, factionId);
        }

        void raidClaim(String world, String coordinates, RaidClaim raidClaim) {
            Map<String, RaidClaim> claims = loaded.getRaidClaims()
                    .computeIfAbsent(world, ignored -> new HashMap<>());
            claims.put(coordinates, raidClaim);
        }

        @Override
        public BoardState load() {
            return failLoad ? null : loaded;
        }

        @Override
        public void save(BoardState data, boolean sync) {
            saved = data;
        }

        @Override
        public String name() {
            return "test-board";
        }
    }

    private static final class TestFaction extends MemoryFaction {

        TestFaction(String id) {
            super(id);
        }

        @Override
        public void resetPerms() {
        }

        @Override
        public void setDefaultPerms() {
        }
    }
}
