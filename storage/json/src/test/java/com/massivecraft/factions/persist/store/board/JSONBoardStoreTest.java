package com.massivecraft.factions.persist.store.board;

import com.google.gson.Gson;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.storage.json.OrderedJsonWriter;
import com.massivecraft.factions.structure.RaidClaim;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    @ParameterizedTest
    @ValueSource(strings = {"board.json.tmp", "board-raid-claims.json.tmp", "board.json.pending.tmp"})
    void firstLegacySaveCanRetryWithoutReloading(String blockedFile) throws Exception {
        File file = StorageTestSupport.copyFixture("board.json", temporaryDirectory);
        JSONBoardStore store = new JSONBoardStore(file, gson);
        byte[] original = Files.readAllBytes(file.toPath());
        Path obstruction = Files.createDirectory(temporaryDirectory.resolve(blockedFile));
        assertThrows(JsonStorageException.class, () -> store.save(raidBoard(), true));
        assertArrayEquals(original, Files.readAllBytes(file.toPath()));
        Files.delete(obstruction);

        store.save(raidBoard(), true);
        assertArrayEquals(original, Files.readAllBytes(temporaryDirectory.resolve("board.json.bak")));
        assertEquals(1_000L, store.load().getRaidClaims().get("world").get("4,-2").getExpiresAt());
    }

    @Test
    void emptyBackupFromAnotherRevisionCannotStandInForMissingMetadata() throws Exception {
        Path board = temporaryDirectory.resolve("board.json");
        Path raids = temporaryDirectory.resolve("board-raid-claims.json");
        JSONBoardStore store = new JSONBoardStore(board.toFile(), gson);
        store.save(new BoardState(), true);
        store.save(raidBoard(), true);
        byte[] original = Files.readAllBytes(board);
        Files.delete(raids);
        assertThrows(JsonStorageException.class, () -> store.save(new BoardState(), true));
        assertArrayEquals(original, Files.readAllBytes(board));
        assertFalse(Files.exists(raids));
    }

    @Test
    void missingLiveMetadataCannotBeAssumedEmptyWithPriorRaidClaims() throws Exception {
        Path board = temporaryDirectory.resolve("board.json");
        Path raids = temporaryDirectory.resolve("board-raid-claims.json");
        JSONBoardStore store = new JSONBoardStore(board.toFile(), gson);
        store.save(raidBoard(), true);
        store.save(raidBoard(), true);
        byte[] original = Files.readAllBytes(board);
        Files.delete(raids);
        assertThrows(JsonStorageException.class, () -> store.save(new BoardState(), true));
        assertArrayEquals(original, Files.readAllBytes(board));
        assertEquals(1_000L, store.load().getRaidClaims().get("world").get("4,-2").getExpiresAt());
    }

    @Test
    void downgradeKeepsMatchingExpiriesAndStopsOnConflictingOwners() throws Exception {
        Path board = temporaryDirectory.resolve("board.json");
        Path raids = temporaryDirectory.resolve("board-raid-claims.json");
        JSONBoardStore store = new JSONBoardStore(board.toFile(), gson);
        store.save(raidBoard(), true);
        byte[] metadata = Files.readAllBytes(raids);
        // A build unaware of the sidecar rewrites just the primary document.
        Files.write(board, "{\"world\":{\"4,-2\":\"10\",\"4,0\":\"11\"}}".getBytes(StandardCharsets.UTF_8));
        assertEquals(1_000L, store.load().getRaidClaims().get("world").get("4,-2").getExpiresAt());
        byte[] changed = "{\"world\":{\"4,-2\":\"11\"}}".getBytes(StandardCharsets.UTF_8);
        Files.write(board, changed);
        JsonStorageException failure = assertThrows(JsonStorageException.class, store::load);
        assertTrue(failure.getMessage().contains("world:4,-2"));
        assertTrue(failure.getMessage().contains("matching"));
        assertThrows(JsonStorageException.class, () -> store.save(new BoardState(), true));
        assertArrayEquals(changed, Files.readAllBytes(board));
        assertArrayEquals(metadata, Files.readAllBytes(raids));
    }

    @ParameterizedTest
    @ValueSource(strings = {"board.json.tmp", "board-raid-claims.json.tmp", "board.json.pending.tmp"})
    void failedStagingLeavesBothLiveFilesIntact(String blockedFile) throws Exception {
        File file = temporaryDirectory.resolve("board.json").toFile();
        Path raids = temporaryDirectory.resolve("board-raid-claims.json");
        JSONBoardStore store = new JSONBoardStore(file, gson);
        store.save(new BoardState(), true);
        byte[] previousClaims = Files.readAllBytes(file.toPath());
        byte[] previousRaids = Files.readAllBytes(raids);
        Files.createDirectory(temporaryDirectory.resolve(blockedFile));

        try (OrderedJsonWriter writer = new OrderedJsonWriter(Logger.getAnonymousLogger())) {
            JSONBoardStore queued = new JSONBoardStore(file, gson, writer);
            assertThrows(JsonStorageException.class, () -> queued.save(raidBoard(), true));
        }

        assertArrayEquals(previousClaims, Files.readAllBytes(file.toPath()));
        assertArrayEquals(previousRaids, Files.readAllBytes(raids));
        BoardState reloaded = new JSONBoardStore(file, gson).load();
        assertTrue(reloaded.getClaims().isEmpty());
        assertTrue(reloaded.getRaidClaims().isEmpty());
        assertFalse(Files.exists(temporaryDirectory.resolve("board.json.pending")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"board.json", "board-raid-claims.json"})
    void corruptHalfRestoresBothBackupsWithoutConvertingRaidLandToPermanentLand(String damaged) throws Exception {
        File file = temporaryDirectory.resolve("board.json").toFile();
        JSONBoardStore store = new JSONBoardStore(file, gson);
        store.save(raidBoard(), true);
        store.save(new BoardState(), true);
        Files.write(temporaryDirectory.resolve(damaged), "broken".getBytes(StandardCharsets.UTF_8));

        BoardState restored = store.load();
        assertEquals("10", restored.getClaims().get("world").get("4,-2"));
        assertEquals(1_000L, restored.getRaidClaims().get("world").get("4,-2").getExpiresAt());
        assertTrue(Files.exists(temporaryDirectory.resolve(damaged + ".corrupt")));
        assertEquals(restored.getClaims(), new JSONBoardStore(file, gson).load().getClaims());
    }

    @Test
    void secondBackupFailureCannotRotateOnlyTheFirstBackup() throws Exception {
        File file = temporaryDirectory.resolve("board.json").toFile();
        JSONBoardStore store = new JSONBoardStore(file, gson);
        store.save(raidBoard(), true);
        store.save(new BoardState(), true);
        Path backup = temporaryDirectory.resolve("board.json.bak");
        byte[] previous = Files.readAllBytes(backup);
        Files.createDirectory(temporaryDirectory.resolve("board-raid-claims.json.bak.tmp"));

        assertThrows(JsonStorageException.class, () -> store.save(raidBoard(), true));
        assertArrayEquals(previous, Files.readAllBytes(backup));
        assertTrue(store.load().getClaims().isEmpty());
        assertTrue(store.load().getRaidClaims().isEmpty());
    }

    @Test
    void mismatchedBackupOwnersCannotReplaceEitherLiveDocument() throws Exception {
        Path board = temporaryDirectory.resolve("board.json");
        Path raids = temporaryDirectory.resolve("board-raid-claims.json");
        JSONBoardStore store = new JSONBoardStore(board.toFile(), gson);
        store.save(raidBoard(), true);
        store.save(new BoardState(), true);
        Files.write(temporaryDirectory.resolve("board.json.bak"), "{}".getBytes(StandardCharsets.UTF_8));
        byte[] liveClaims = Files.readAllBytes(board);
        byte[] corruptRaids = "broken".getBytes(StandardCharsets.UTF_8);
        Files.write(raids, corruptRaids);

        assertThrows(JsonStorageException.class, store::load);
        assertArrayEquals(liveClaims, Files.readAllBytes(board));
        assertArrayEquals(corruptRaids, Files.readAllBytes(raids));
    }

    @Test
    void mismatchedRaidOwnerIsRejectedBeforeQueueingEitherFile() {
        File file = temporaryDirectory.resolve("board.json").toFile();
        JSONBoardStore store = new JSONBoardStore(file, gson);
        BoardState invalid = new BoardState(Collections.emptyMap(), raidBoard().getRaidClaims());
        assertThrows(JsonStorageException.class, () -> store.save(invalid, false));
        assertFalse(file.exists());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void restartFinishesOnlyThePendingRevision(int replacements) throws Exception {
        File file = interruptedSave(replacements);

        BoardState loaded = new JSONBoardStore(file, gson).load();
        assertEquals("10", loaded.getClaims().get("world").get("4,-2"));
        RaidClaim raid = loaded.getRaidClaims().get("world").get("4,-2");
        assertEquals("10", raid.getFactionId());
        assertEquals(1_000L, raid.getExpiresAt());
        assertFalse(Files.exists(temporaryDirectory.resolve("board.json.tmp")));
        assertFalse(Files.exists(temporaryDirectory.resolve("board-raid-claims.json.tmp")));
        assertFalse(Files.exists(temporaryDirectory.resolve("board.json.pending")));
        assertEquals(1_000L, new JSONBoardStore(file, gson).load()
                .getRaidClaims().get("world").get("4,-2").getExpiresAt());
    }

    @Test
    void nextSaveFinishesPendingRevisionBeforeRotatingItsBackup() throws Exception {
        File file = interruptedSave(1);
        JSONBoardStore store = new JSONBoardStore(file, gson);
        store.save(new BoardState(), true);
        assertTrue(store.load().getClaims().isEmpty());
        assertFalse(Files.exists(temporaryDirectory.resolve("board.json.pending")));
        assertEquals("10", StorageTestSupport.readVersionedData(temporaryDirectory.resolve("board.json.bak").toFile())
                .getAsJsonObject("world").get("4,-2").getAsString());
        assertEquals(1_000L, StorageTestSupport.readVersionedData(
                temporaryDirectory.resolve("board-raid-claims.json.bak").toFile())
                .getAsJsonObject("world").getAsJsonObject("4,-2").get("expiresAt").getAsLong());
    }

    @Test
    void interruptedBackupRotationCompletesBeforeRecoveringTheLivePair() throws Exception {
        File file = temporaryDirectory.resolve("board.json").toFile();
        JSONBoardStore store = new JSONBoardStore(file, gson);
        store.save(raidBoard(), true);
        store.save(new BoardState(), true);
        Path left = temporaryDirectory.resolve("board.json.bak");
        Path right = temporaryDirectory.resolve("board-raid-claims.json.bak");
        Path marker = temporaryDirectory.resolve("board.json.bak.pending");
        writeMarker(left, right, marker);
        Files.move(right, temporaryDirectory.resolve("board-raid-claims.json.bak.tmp"));
        Files.write(right, "{}".getBytes(StandardCharsets.UTF_8));
        Files.write(file.toPath(), "broken".getBytes(StandardCharsets.UTF_8));

        BoardState restored = store.load();
        assertFalse(Files.exists(marker));
        assertEquals("10", restored.getClaims().get("world").get("4,-2"));
        assertEquals(1_000L, restored.getRaidClaims().get("world").get("4,-2").getExpiresAt());
    }

    @Test
    void recoveryCannotOverwriteANewerLiveFormat() throws Exception {
        File file = interruptedSave(0);
        byte[] newer = "{\"formatVersion\":2,\"data\":{}}".getBytes(StandardCharsets.UTF_8);
        Files.write(file.toPath(), newer);

        assertThrows(JsonStorageException.class, () -> new JSONBoardStore(file, gson).load());
        assertArrayEquals(newer, Files.readAllBytes(file.toPath()));
        assertTrue(Files.exists(temporaryDirectory.resolve("board.json.pending")));
    }

    @Test
    void missingStagedMetadataBlocksLoadingAndFurtherWrites() throws Exception {
        File file = interruptedSave(1);
        Files.delete(temporaryDirectory.resolve("board-raid-claims.json.tmp"));
        JSONBoardStore store = new JSONBoardStore(file, gson);

        assertThrows(JsonStorageException.class, store::load);
        assertThrows(JsonStorageException.class, () -> store.save(new BoardState(), true));
        assertTrue(Files.exists(temporaryDirectory.resolve("board.json.pending")));
        assertTrue(StorageTestSupport.readVersionedData(file).has("world"));
    }

    private File interruptedSave(int replacements) throws Exception {
        Path claims = temporaryDirectory.resolve("board.json");
        Path raids = temporaryDirectory.resolve("board-raid-claims.json");
        JSONBoardStore store = new JSONBoardStore(claims.toFile(), gson);
        store.save(new BoardState(), true);
        store.save(raidBoard(), true);

        // Recreate the disk state after the marker was synced and before cleanup.
        writeMarker(claims, raids, temporaryDirectory.resolve("board.json.pending"));
        if (replacements < 1) undoReplacement(claims);
        if (replacements < 2) undoReplacement(raids);
        return claims.toFile();
    }

    private void writeMarker(Path claims, Path raids, Path marker) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update(Files.readAllBytes(claims));
        digest.update((byte) 0);
        Files.write(marker, digest.digest(Files.readAllBytes(raids)));
    }

    private void undoReplacement(Path file) throws Exception {
        Files.move(file, temporaryDirectory.resolve(file.getFileName() + ".tmp"));
        Files.copy(temporaryDirectory.resolve(file.getFileName() + ".bak"), file);
    }

    private static BoardState raidBoard() {
        return new BoardState(
                Collections.singletonMap("world", Collections.singletonMap("4,-2", "10")),
                Collections.singletonMap("world", Collections.singletonMap("4,-2", new RaidClaim("10", 100L, 1_000L)))
        );
    }

    @Test
    void raidMetadataSurvivesSynchronousSave() throws Exception {
        File file = temporaryDirectory.resolve("raid-board.json").toFile();
        JSONBoardStore store = new JSONBoardStore(file, gson);
        store.save(raidBoard(), true);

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
