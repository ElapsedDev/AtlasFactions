package com.massivecraft.factions.persist.store.records;

import com.google.gson.Gson;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionActionRecord;
import com.massivecraft.factions.modules.records.FactionRecords;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JSONFactionRecordsStoreTest {

    @TempDir
    Path temporaryDirectory;

    private Gson gson;

    @BeforeEach
    void setUp() {
        gson = StorageTestSupport.createGson();
    }

    @Test
    void missingFileLoadsAsEmptyMap() {
        File file = temporaryDirectory.resolve("missing-records.json").toFile();
        JSONFactionRecordsStore store = new JSONFactionRecordsStore(file, gson);

        assertTrue(store.load().isEmpty());
    }

    @Test
    void fixtureLoadsTypedRecordAndSurvivesSynchronousSave() throws Exception {
        File file = StorageTestSupport.copyFixture("faction_actions.json", temporaryDirectory);
        JSONFactionRecordsStore store = new JSONFactionRecordsStore(file, gson);

        Map<String, FactionRecords> firstLoad = store.load();
        List<FactionActionRecord> bankActions = firstLoad.get("10").getActions(FactionAction.BANK);

        assertEquals(1, firstLoad.size());
        assertEquals(1, bankActions.size());
        assertEquals(FactionAction.BANK, bankActions.get(0).getAction());
        assertEquals(1700000000100L, bankActions.get(0).getTimestamp());

        store.save(firstLoad, true);

        List<FactionActionRecord> reloadedActions = store.load().get("10").getActions(FactionAction.BANK);
        assertEquals(1, reloadedActions.size());
        assertEquals(FactionAction.BANK, reloadedActions.get(0).getAction());
        assertEquals(1700000000100L, reloadedActions.get(0).getTimestamp());
        assertTrue(StorageTestSupport.readVersionedData(file).has("10"));
    }
}
