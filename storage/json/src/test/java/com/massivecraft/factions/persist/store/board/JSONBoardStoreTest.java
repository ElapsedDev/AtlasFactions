package com.massivecraft.factions.persist.store.board;

import com.google.gson.Gson;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import com.massivecraft.factions.structure.RaidClaim;
import com.massivecraft.factions.storage.json.JsonStorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JSONBoardStoreTest {

    @TempDir
    Path temporaryDirectory;

    private Gson gson;

    @BeforeEach
    void setUp() {
        gson = StorageTestSupport.createGson();
    }

    @Test
    void missingFileLoadsAsEmptyState() {
        File file = temporaryDirectory.resolve("missing-board.json").toFile();
        JSONBoardStore store = new JSONBoardStore(file, gson);

        assertTrue(store.load().getClaims().isEmpty());
        assertTrue(store.load().getRaidClaims().isEmpty());
    }

    @Test
    void fixtureLoadsClaimsAndSurvivesSynchronousSave() throws Exception {
        File file = StorageTestSupport.copyFixture("board.json", temporaryDirectory);
        JSONBoardStore store = new JSONBoardStore(file, gson);

        BoardState firstLoad = store.load();

        assertEquals(1, firstLoad.getClaims().size());
        assertEquals(2, firstLoad.getClaims().get("fixture_world").size());
        assertEquals("10", firstLoad.getClaims().get("fixture_world").get("4,-2"));
        assertEquals("10", firstLoad.getClaims().get("fixture_world").get("5,-2"));
        assertTrue(firstLoad.getRaidClaims().isEmpty());

        store.save(firstLoad, true);

        assertEquals(firstLoad.getClaims(), store.load().getClaims());
        assertTrue(StorageTestSupport.readVersionedData(file).has("fixture_world"));
        assertTrue(StorageTestSupport.readVersionedData(
                temporaryDirectory.resolve("board-raid-claims.json").toFile()
        ).entrySet().isEmpty());
    }

    @Test
    void raidMetadataSurvivesSynchronousSave() throws Exception {
        File file = temporaryDirectory.resolve("raid-board.json").toFile();
        JSONBoardStore store = new JSONBoardStore(file, gson);
        Map<String, Map<String, String>> claims = new HashMap<>();
        Map<String, String> worldClaims = new HashMap<>();
        worldClaims.put("4,-2", "10");
        claims.put("world", worldClaims);

        Map<String, Map<String, RaidClaim>> raidClaims = new HashMap<>();
        Map<String, RaidClaim> worldRaidClaims = new HashMap<>();
        worldRaidClaims.put("4,-2", new RaidClaim("10", 100L, 1_000L));
        raidClaims.put("world", worldRaidClaims);

        store.save(new BoardState(claims, raidClaims), true);

        RaidClaim loaded = store.load().getRaidClaims().get("world").get("4,-2");
        assertEquals("10", loaded.getFactionId());
        assertEquals(100L, loaded.getCreatedAt());
        assertEquals(1_000L, loaded.getExpiresAt());
        assertTrue(StorageTestSupport.readVersionedData(
                temporaryDirectory.resolve("raid-board-raid-claims.json").toFile()
        ).has("world"));
    }

    @Test
    void malformedClaimCoordinatesStopBoardLoading() throws Exception {
        File file = temporaryDirectory.resolve("invalid-board.json").toFile();
        Files.write(
                file.toPath(),
                "{\"world\":{\"not-coordinates\":\"10\"}}".getBytes(StandardCharsets.UTF_8)
        );

        assertThrows(JsonStorageException.class, () -> new JSONBoardStore(file, gson).load());
    }
}
