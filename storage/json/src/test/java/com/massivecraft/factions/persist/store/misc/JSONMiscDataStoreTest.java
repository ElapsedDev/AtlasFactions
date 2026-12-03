package com.massivecraft.factions.persist.store.misc;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import com.massivecraft.factions.structure.FactionTagReserve;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JSONMiscDataStoreTest {

    private static final UUID PLAYER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @TempDir
    Path temporaryDirectory;

    private Gson gson;

    @BeforeEach
    void setUp() {
        gson = StorageTestSupport.createGson();
    }

    @Test
    void missingFileLoadsDefaultState() {
        File file = temporaryDirectory.resolve("missing-misc-data.json").toFile();
        JSONMiscDataStore store = new JSONMiscDataStore(file, gson);

        MiscDataState state = store.load();

        assertTrue(state.homes.isEmpty());
        assertTrue(state.reservedTags.isEmpty());
    }

    @Test
    void fixtureLoadsMiscellaneousDataAndSurvivesSynchronousSave() throws Exception {
        File file = StorageTestSupport.copyFixture("misc_data.json", temporaryDirectory);
        JSONMiscDataStore store = new JSONMiscDataStore(file, gson);

        MiscDataState firstLoad = store.load();

        assertEquals(1700000000200L, firstLoad.homes.get(PLAYER_ID).get("home"));
        assertEquals(1, firstLoad.reservedTags.size());

        FactionTagReserve reservedTag = firstLoad.reservedTags.iterator().next();
        assertEquals(PLAYER_ID.toString(), reservedTag.getPlayer());
        assertEquals("ReservedFixtureTag", reservedTag.getFaction());

        store.save(firstLoad, true);

        MiscDataState secondLoad = store.load();
        assertEquals(firstLoad.homes, secondLoad.homes);
        assertEquals(1, secondLoad.reservedTags.size());
        assertTrue(StorageTestSupport.readVersionedData(file).has("homes"));
    }

    @Test
    void namespacedGlobalFeatureDataSurvivesLoadAndSave() throws Exception {
        File file = temporaryDirectory.resolve("future-misc-data.json").toFile();
        String featureData = "{\"exampleaddon:global\":{\"season\":4,"
                + "\"flags\":{\"enabled\":true}}}";
        String content = "{\"formatVersion\":1,\"data\":{\"featureData\":" + featureData
                + ",\"homes\":{},\"reservedTags\":[]}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONMiscDataStore store = new JSONMiscDataStore(file, gson);

        store.save(store.load(), true);

        JsonObject saved = StorageTestSupport.readVersionedData(file);
        assertEquals(new JsonParser().parse(featureData), saved.get("featureData"));
    }
}
