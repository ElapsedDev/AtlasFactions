package com.massivecraft.factions;

import com.massivecraft.factions.persist.MemoryBoard;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.persist.MemoryFactions;
import com.massivecraft.factions.persist.store.board.BoardStore;
import com.massivecraft.factions.persist.store.board.BoardState;
import com.massivecraft.factions.persist.store.factions.FactionsStore;
import com.massivecraft.factions.persist.store.fplayers.FPlayersStore;
import com.massivecraft.factions.structure.RaidClaim;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManagerLifecycleTest {

    @AfterEach
    void clearManagers() {
        Factions.instance = null;
        FPlayers.instance = null;
        Board.instance = null;
    }

    @Test
    void duplicateInitializationFailsBeforeReplacingActiveManagers() {
        Factions.initialize(new TestFactionsStore());
        FPlayers.initialize(new TestFPlayersStore());
        Board.instance = new MemoryBoard(new TestBoardStore());
        Factions factions = Factions.getInstance();
        FPlayers players = FPlayers.getInstance();
        Board board = Board.getInstance();

        assertThrows(IllegalStateException.class, Factions::initialize);
        assertThrows(IllegalStateException.class, FPlayers::initialize);
        assertThrows(IllegalStateException.class, () -> Factions.initialize(new TestFactionsStore()));
        assertThrows(IllegalStateException.class, () -> FPlayers.initialize(new TestFPlayersStore()));
        assertThrows(IllegalStateException.class, Board::initialize);
        assertSame(factions, Factions.getInstance());
        assertSame(players, FPlayers.getInstance());
        assertSame(board, Board.getInstance());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shutdownFlushesEachActiveManagerWithRequestedSyncMode(boolean sync) {
        TestFactionsStore factionsStore = new TestFactionsStore();
        TestFPlayersStore fPlayersStore = new TestFPlayersStore();
        TestBoardStore boardStore = new TestBoardStore();
        Factions.initialize(factionsStore);
        FPlayers.initialize(fPlayersStore);
        Board.instance = new MemoryBoard(boardStore);

        Factions.shutdown(sync);
        FPlayers.shutdown(sync);
        Board.shutdown(sync);

        assertEquals(1, factionsStore.saveCount);
        assertEquals(1, fPlayersStore.saveCount);
        assertEquals(1, boardStore.saveCount);
        assertEquals(sync, factionsStore.lastSync);
        assertEquals(sync, fPlayersStore.lastSync);
        assertEquals(sync, boardStore.lastSync);
    }

    @Test
    void shutdownIsSafeWhenManagersWereNeverInitialized() {
        assertDoesNotThrow(() -> Factions.shutdown(true));
        assertDoesNotThrow(() -> FPlayers.shutdown(true));
        assertDoesNotThrow(() -> Board.shutdown(true));
    }

    @Test
    void managerAccessFailsOutsideTheActiveLifecycle() {
        assertThrows(IllegalStateException.class, Factions::getInstance);
        assertThrows(IllegalStateException.class, FPlayers::getInstance);

        Factions.initialize(new TestFactionsStore());
        FPlayers.initialize(new TestFPlayersStore());

        assertDoesNotThrow(Factions::getInstance);
        assertDoesNotThrow(FPlayers::getInstance);

        Factions.shutdown(true);
        FPlayers.shutdown(true);

        assertThrows(IllegalStateException.class, Factions::getInstance);
        assertThrows(IllegalStateException.class, FPlayers::getInstance);
    }

    @Test
    void publicInitializationCannotSelectPlatformStorage() {
        assertThrows(IllegalStateException.class, Factions::initialize);
        assertThrows(IllegalStateException.class, FPlayers::initialize);
    }

    @Test
    void expiredRaidMetadataAndItsNormalClaimAreRemovedTogether() {
        TestFactionsStore factionsStore = new TestFactionsStore();
        factionsStore.faction("10");
        Factions.instance = new MemoryFactions(factionsStore);

        TestBoardStore boardStore = new TestBoardStore();
        boardStore.claim("world", "4,-2", "10");
        boardStore.raidClaim("world", "4,-2", new RaidClaim("10", 100L, 200L));
        MemoryBoard board = new MemoryBoard(boardStore);
        assertTrue(board.load());

        assertEquals(1, board.removeExpiredRaidClaims(200L));
        assertEquals("0", board.getIdAt(new FLocation("world", 4, -2)));
        assertFalse(board.isRaidClaim(new FLocation("world", 4, -2)));
    }

    private static final class TestFactionsStore implements FactionsStore {

        private final Map<String, Faction> loaded = new HashMap<>();
        private int saveCount;
        private boolean lastSync;

        void faction(String id) {
            loaded.put(id, create(id));
        }

        @Override
        public Map<String, Faction> load() {
            return loaded;
        }

        @Override
        public void save(Map<String, Faction> data, boolean sync) {
            saveCount++;
            lastSync = sync;
        }

        @Override
        public String name() {
            return "test-factions";
        }

        @Override
        public Faction create(String id) {
            return new TestFaction(id);
        }
    }

    private static final class TestFPlayersStore implements FPlayersStore {

        private int saveCount;
        private boolean lastSync;

        @Override
        public Map<String, FPlayer> load() {
            return Collections.emptyMap();
        }

        @Override
        public void save(Map<String, FPlayer> data, boolean sync) {
            saveCount++;
            lastSync = sync;
        }

        @Override
        public String name() {
            return "test-fplayers";
        }

        @Override
        public FPlayer create(String id) {
            return new TestFPlayer(id);
        }
    }

    private static final class TestBoardStore implements BoardStore {

        private final BoardState loaded = new BoardState();
        private int saveCount;
        private boolean lastSync;

        void claim(String world, String coordinates, String factionId) {
            loaded.getClaims().computeIfAbsent(world, ignored -> new HashMap<>())
                    .put(coordinates, factionId);
        }

        void raidClaim(String world, String coordinates, RaidClaim raidClaim) {
            loaded.getRaidClaims().computeIfAbsent(world, ignored -> new HashMap<>())
                    .put(coordinates, raidClaim);
        }

        @Override
        public BoardState load() {
            return loaded;
        }

        @Override
        public void save(BoardState data, boolean sync) {
            saveCount++;
            lastSync = sync;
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

    private static final class TestFPlayer extends MemoryFPlayer {

        TestFPlayer(String id) {
            super(id);
        }

        @Override
        public void remove() {
        }
    }
}
