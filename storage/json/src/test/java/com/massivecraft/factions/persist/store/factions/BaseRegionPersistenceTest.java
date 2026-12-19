package com.massivecraft.factions.persist.store.factions;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import com.massivecraft.factions.storage.json.JsonStorageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaseRegionPersistenceTest {

    private static final String REGION = "{\"claims\":[{\"x\":-3,\"z\":7,\"world\":\"world\"}]}";
    private static final FLocation BASE = new FLocation("world", -3, 7);

    @TempDir
    Path directory;

    @Test
    void selectedChunksSurviveRestartAndRemovedChunksStayRemoved() throws IOException {
        write("{\"formatVersion\":1,\"data\":{\"10\":{\"tag\":\"Ember\"}}}");
        JSONFactionsStore store = openStore();
        Map<String, Faction> factions = store.load();
        Faction faction = factions.get("10");
        Region region = new Region();
        FLocation other = new FLocation("nether", -3, 7);
        region.addClaim(BASE);
        region.addClaim(other);
        faction.setBaseRegion(region);
        store.save(factions, true);
        region.reset();

        Map<String, Faction> reloaded = openStore().load();
        Faction restored = reloaded.get("10");
        assertTrue(restored.isInsideBaseRegion(BASE));
        assertTrue(restored.isInsideBaseRegion(other));
        assertFalse(restored.isInsideBaseRegion(new FLocation("world", -2, 7)));

        restored.getBaseRegion().removeClaim(other);
        store.save(reloaded, true);
        JsonObject saved = StorageTestSupport.readVersionedData(file()).getAsJsonObject("10");
        assertEquals(new JsonParser().parse(REGION), saved.get("baseRegion"));
        Faction reduced = openStore().load().get("10");
        assertTrue(reduced.isInsideBaseRegion(BASE));
        assertFalse(reduced.isInsideBaseRegion(other));

        restored.clearBaseRegion();
        store.save(reloaded, true);
        assertNull(openStore().load().get("10").getBaseRegion());
    }

    @Test
    void legacyRegionMigratesAlongsideMissingNullAndEmptySelections() throws IOException {
        write("{\"10\":{\"baseRegion\":" + REGION + "},\"11\":{},"
                + "\"12\":{\"baseRegion\":null},\"13\":{\"baseRegion\":{\"claims\":[]}}}");
        Map<String, Faction> factions = openStore().load();
        assertTrue(factions.get("10").isInsideBaseRegion(BASE));
        openStore().save(factions, true);
        Map<String, Faction> restored = openStore().load();
        assertTrue(restored.get("10").isInsideBaseRegion(BASE));
        assertNull(restored.get("11").getBaseRegion());
        assertNull(restored.get("12").getBaseRegion());
        assertTrue(restored.get("13").getBaseRegion().isEmpty());
    }

    @Test
    void incompleteCoordinatesCannotSilentlyBecomeAClaimAtZero() throws IOException {
        String invalid = "{\"10\":{\"baseRegion\":{\"claims\":[{\"world\":\"world\",\"x\":-3}]}}}";
        write(invalid);
        assertThrows(JsonStorageException.class, openStore()::load);
        assertEquals(invalid, new String(Files.readAllBytes(file().toPath()), StandardCharsets.UTF_8));
    }

    @Test
    void malformedSelectionsRecoverTheLastGoodRegionFromBackup() throws IOException {
        String valid = "{\"formatVersion\":1,\"data\":{\"10\":{\"baseRegion\":" + REGION + "}}}";
        Files.write(directory.resolve("factions.json.bak"), valid.getBytes(StandardCharsets.UTF_8));
        for (String invalid : new String[]{"{}", "{\"claims\":[null]}",
                "{\"claims\":[{\"x\":1,\"z\":2,\"world\":\" \"}]}",
                "{\"claims\":[{\"x\":1.5,\"z\":2,\"world\":\"world\"}]}",
                "{\"claims\":[{\"x\":0,\"z\":2147483648,\"world\":\"world\"}]}"}) {
            write("{\"formatVersion\":1,\"data\":{\"10\":{\"baseRegion\":" + invalid + "}}}");
            assertTrue(openStore().load().get("10").isInsideBaseRegion(BASE), invalid);
            assertEquals(valid, new String(Files.readAllBytes(file().toPath()), StandardCharsets.UTF_8));
        }
    }

    private JSONFactionsStore openStore() {
        return new JSONFactionsStore(file(), StorageTestSupport.createGson());
    }

    private File file() {
        return directory.resolve("factions.json").toFile();
    }

    private void write(String content) throws IOException {
        Files.write(file().toPath(), content.getBytes(StandardCharsets.UTF_8));
    }
}
