package com.massivecraft.factions.persist.store.fplayers;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.structure.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JSONFPlayersStoreTest {

    private static final String PLAYER_ID = "00000000-0000-0000-0000-000000000001";

    @TempDir
    Path temporaryDirectory;

    private Gson gson;

    @BeforeEach
    void setUp() {
        gson = StorageTestSupport.createGson();
    }

    @Test
    void missingFileLoadsAsEmptyMap() {
        File file = temporaryDirectory.resolve("missing-players.json").toFile();
        JSONFPlayersStore store = new JSONFPlayersStore(file, gson);

        assertTrue(store.load().isEmpty());
    }

    @Test
    void playerFixtureSurvivesMigrationAndReload() throws Exception {
        File file = StorageTestSupport.copyFixture("players.json", temporaryDirectory);
        JSONFPlayersStore store = new JSONFPlayersStore(file, gson);

        Map<String, FPlayer> players = store.load();
        assertFixturePlayer(players);

        store.save(players, true);

        JsonObject savedPlayer = StorageTestSupport.readVersionedData(file).getAsJsonObject(PLAYER_ID);
        assertEquals(8.5, savedPlayer.get("power").getAsDouble());
        assertEquals(3, savedPlayer.get("kills").getAsInt());
        assertEquals(2, savedPlayer.get("deaths").getAsInt());
        assertFixturePlayer(store.load());
    }

    @Test
    void warpPromptKeepsBothLegacyJsonFieldsWithoutResumingAChatPromptAfterRestart() throws Exception {
        File file = StorageTestSupport.copyFixture("players.json", temporaryDirectory);
        JSONFPlayersStore store = new JSONFPlayersStore(file, gson);
        Map<String, FPlayer> players = store.load();
        FPlayer player = players.get(PLAYER_ID);
        player.setEnteringPassword(true, "vault");
        store.save(players, true);

        JsonObject saved = StorageTestSupport.readVersionedData(file).getAsJsonObject(PLAYER_ID);
        assertTrue(saved.has("enteringPassword"), "The legacy password flag must stay in players.json");
        assertTrue(saved.get("enteringPassword").getAsBoolean());
        assertEquals("vault", saved.get("enteringPasswordWarp").getAsString());
        assertTrue(player.isEnteringPassword(), "Saving must not cancel a live prompt");
        FPlayer restored = store.load().get(PLAYER_ID);
        assertFalse(restored.isEnteringPassword(), "A prompt needs a live session and timeout");
        assertEquals("", restored.getEnteringWarp());

        player.setEnteringPassword(false, "");
        store.save(players, true);
        saved = StorageTestSupport.readVersionedData(file).getAsJsonObject(PLAYER_ID);
        assertFalse(saved.get("enteringPassword").getAsBoolean());
        assertEquals("", saved.get("enteringPasswordWarp").getAsString());
    }

    private static void assertFixturePlayer(Map<String, FPlayer> players) {
        FPlayer player = players.get(PLAYER_ID);

        assertEquals(1, players.size());
        assertEquals(PLAYER_ID, player.getId());
        assertEquals("10", player.getFactionId());
        assertEquals(Role.NORMAL, player.getRole());
        assertEquals(1.5, player.getPowerBoost());
        assertEquals(8, player.getMapHeight());
        assertTrue(player.willAutoLeave());
        assertFalse(player.isAlt());
    }

    @Test
    void unversionedPlayerMissingAddedFieldsReceivesSchemaDefaults() throws Exception {
        File file = temporaryDirectory.resolve("minimal-players.json").toFile();
        String content = "{\"" + PLAYER_ID + "\":{\"name\":\"MinimalPlayer\"}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFPlayersStore store = new JSONFPlayersStore(file, gson);

        FPlayer player = store.load().get(PLAYER_ID);

        assertEquals(PLAYER_ID, player.getId());
        assertEquals("0", player.getFactionId());
        assertEquals(Role.NORMAL, player.getRole());
        assertEquals(Conf.mapHeight, player.getMapHeight());
        assertTrue(player.willAutoLeave());

        Map<String, FPlayer> migrated = store.load();
        store.save(migrated, false);

        FPlayer reloaded = store.load().get(PLAYER_ID);
        assertEquals("0", reloaded.getFactionId());
        assertEquals(Role.NORMAL, reloaded.getRole());
        assertTrue(reloaded.willAutoLeave());
        assertTrue(StorageTestSupport.readVersionedData(file).has(PLAYER_ID));
    }

    @Test
    void namespacedFeatureDataSurvivesOlderCopyAndSavePath() throws Exception {
        File file = temporaryDirectory.resolve("future-player-data.json").toFile();
        String featureData = "{\"exampleaddon:progress\":{\"mission\":\"capture\","
                + "\"progress\":7,\"rewards\":[\"money\",\"power\"]}}";
        String content = "{\"formatVersion\":1,\"data\":{\"" + PLAYER_ID
                + "\":{\"featureData\":" + featureData + "}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFPlayersStore store = new JSONFPlayersStore(file, gson);

        JSONFPlayer loaded = (JSONFPlayer) store.load().get(PLAYER_ID);
        Map<String, FPlayer> copied = new HashMap<>();
        copied.put(PLAYER_ID, new JSONFPlayer(loaded));
        store.save(copied, true);

        JsonObject savedPlayer = StorageTestSupport.readVersionedData(file).getAsJsonObject(PLAYER_ID);
        assertEquals(new JsonParser().parse(featureData), savedPlayer.get("featureData"));
    }

    @Test
    void nonUuidPlayerKeyStopsInsteadOfDroppingPlayerData() throws Exception {
        File file = temporaryDirectory.resolve("invalid-player-key.json").toFile();
        Files.write(file.toPath(), "{\"PlayerName\":{}}".getBytes(StandardCharsets.UTF_8));

        assertThrows(JsonStorageException.class, () -> new JSONFPlayersStore(file, gson).load());

        String uppercaseId = "abcdefab-cdef-abcd-efab-cdefabcdefab".toUpperCase(Locale.ROOT);
        String uppercaseContent = "{\"" + uppercaseId + "\":{}}";
        Files.write(file.toPath(), uppercaseContent.getBytes(StandardCharsets.UTF_8));

        assertThrows(JsonStorageException.class, () -> new JSONFPlayersStore(file, gson).load());
    }
}
