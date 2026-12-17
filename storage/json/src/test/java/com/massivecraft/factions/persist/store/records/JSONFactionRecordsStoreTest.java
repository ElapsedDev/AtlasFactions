package com.massivecraft.factions.persist.store.records;

import com.google.gson.Gson;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionActionRecord;
import com.massivecraft.factions.modules.records.FactionRecords;
import com.massivecraft.factions.modules.records.FactionRoleAction;
import com.massivecraft.factions.modules.records.FactionRotationAction;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import com.massivecraft.factions.storage.json.JsonStorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void roleAndRotationKeepTheirDistinctPayloadsAcrossSaveAndReload() throws Exception {
        File file = temporaryDirectory.resolve("faction_actions.json").toFile();
        String actor = "00000000-0000-0000-0000-000000000001";
        String actions = "{\"10\":{\"actions\":{"
                + "\"ROLE\":[{\"action\":\"ROLE\",\"payload\":{\"UUID\":\"" + actor + "\","
                + "\"victim\":\"River\",\"role\":\"Moderator\",\"date\":100}}],"
                + "\"ROTATION\":[{\"action\":\"ROTATION\",\"payload\":{\"UUID\":\"" + actor + "\","
                + "\"victim\":\"Sky\",\"reason\":\"INVITATION\",\"group\":\"ROSTER\",\"date\":200}}]}}}";
        Files.write(file.toPath(), actions.getBytes(StandardCharsets.UTF_8));
        JSONFactionRecordsStore store = new JSONFactionRecordsStore(file, gson);
        store.save(store.load(), true);

        FactionRecords records = store.load().get("10");
        FactionRoleAction role = assertInstanceOf(FactionRoleAction.class,
                records.getActions(FactionAction.ROLE).get(0));
        assertEquals(actor, role.getUUID());
        assertEquals("River", role.getVictim());
        assertEquals("Moderator", role.getRole());
        assertEquals(100L, role.getTimestamp());
        FactionRotationAction rotation = assertInstanceOf(FactionRotationAction.class,
                records.getActions(FactionAction.ROTATION).get(0));
        assertEquals(actor, rotation.getUUID());
        assertEquals("Sky", rotation.getVictim());
        assertEquals(FactionRotationAction.RotationReason.INVITATION, rotation.getReason());
        assertEquals(FactionRotationAction.RotationGroup.ROSTER, rotation.getGroup());
        assertEquals(200L, rotation.getTimestamp());
        store.save(store.load(), true);
        assertEquals(1, store.load().get("10").getActions(FactionAction.ROLE).size());
    }

    @Test
    void rotationInRoleHistoryStillFailsValidation() throws Exception {
        File file = temporaryDirectory.resolve("faction_actions.json").toFile();
        String actions = "{\"10\":{\"actions\":{\"ROLE\":[{\"action\":\"ROTATION\",\"payload\":{}}]}}}";
        Files.write(file.toPath(), actions.getBytes(StandardCharsets.UTF_8));

        assertThrows(JsonStorageException.class, () -> new JSONFactionRecordsStore(file, gson).load());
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
