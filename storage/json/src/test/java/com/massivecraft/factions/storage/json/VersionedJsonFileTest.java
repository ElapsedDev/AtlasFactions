package com.massivecraft.factions.storage.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.databases.MiscData;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.databases.engine.Persist;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static com.massivecraft.factions.persist.store.StorageTestSupport.readVersionedData;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionedJsonFileTest {

    @TempDir
    Path temporaryDirectory;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    @Test
    void jsonTreeCopyDetachesNestedContainers() {
        JsonObject source = new JsonObject();
        JsonObject nested = new JsonObject();
        JsonArray values = new JsonArray();
        nested.addProperty("value", "original");
        values.add(new JsonPrimitive("one"));
        source.add("nested", nested);
        source.add("values", values);

        JsonObject copy = JsonTreeCopier.copy(source).getAsJsonObject();
        copy.getAsJsonObject("nested").addProperty("value", "changed");
        copy.getAsJsonArray("values").add(new JsonPrimitive("two"));

        assertEquals("original", source.getAsJsonObject("nested").get("value").getAsString());
        assertEquals(1, source.getAsJsonArray("values").size());
        assertEquals("changed", copy.getAsJsonObject("nested").get("value").getAsString());
        assertEquals(2, copy.getAsJsonArray("values").size());
    }

    @Test
    void missingFileReturnsIndependentDefault() {
        File file = temporaryDirectory.resolve("missing.json").toFile();
        VersionedJsonFile<Map<String, String>> storage = stringMapStorage(file);

        Map<String, String> first = storage.load();
        Map<String, String> second = storage.load();

        first.put("changed", "yes");

        assertTrue(second.isEmpty());
        assertFalse(file.exists());
    }

    @Test
    void directoryAtLivePathStopsInsteadOfLoadingDefaults() throws Exception {
        File file = temporaryDirectory.resolve("directory.json").toFile();
        Files.createDirectory(file.toPath());

        assertThrows(JsonStorageException.class, () -> stringMapStorage(file).load());
    }

    @Test
    void rawDocumentLoadsAsFormatZeroAndSavesAsVersionedEnvelope() throws Exception {
        File file = temporaryDirectory.resolve("raw.json").toFile();
        write(file, "{\"name\":\"Atlas\"}");
        VersionedJsonFile<Map<String, String>> storage = stringMapStorage(file);

        Map<String, String> loaded = storage.load();
        storage.save(loaded);

        JsonObject document = parse(file).getAsJsonObject();

        assertEquals("Atlas", loaded.get("name"));
        assertEquals(VersionedJsonFile.CURRENT_FORMAT_VERSION,
                document.get("formatVersion").getAsInt());
        assertEquals("Atlas", document.getAsJsonObject("data").get("name").getAsString());
    }

    @Test
    void blockedWriterCannotRollBackAnyLiveStaticStore() throws Exception {
        File folder = temporaryDirectory.toFile();
        double originalPower = Conf.powerPlayerMax;
        String originalTag = ValueData.getPosition(1);
        UUID player = UUID.randomUUID();
        try {
            try (Persist persist = new Persist(folder, Logger.getAnonymousLogger(), "Faction Chest")) {
                Conf.powerPlayerMax = 80;
                ValueData.setPosition(1, "First");
                MiscData.markHome(player, "mine", 100L);
                persist.save(new Conf());
                persist.save(new ValueData(), "value");
                persist.save(new MiscData(), "misc");

                // Hold the first destination lock so all three writes must validate their
                // previous bytes after the live state advances again.
                VersionedJsonFile<?> first = stringMapStorage(persist.getFile("conf"));
                first.fileLock.lock();
                try {
                    Conf.powerPlayerMax = 120;
                    ValueData.setPosition(1, "Second");
                    MiscData.markHome(player, "mine", 200L);
                    persist.save(new Conf(), "conf", false);
                    persist.save(new ValueData(), "value", false);
                    persist.save(new MiscData(), "misc", false);
                    assertEquals(3, persist.getPendingWriteCount());
                    Conf.powerPlayerMax = 150;
                    ValueData.setPosition(1, "Third");
                    MiscData.markHome(player, "mine", 300L);
                } finally {
                    first.fileLock.unlock();
                }
            }

            assertEquals(150, Conf.powerPlayerMax);
            assertEquals("Third", ValueData.getPosition(1));
            assertEquals(300L, MiscData.getHomeDetectedAt(player, "mine"));
            assertEquals(120, readVersionedData(new File(folder, "conf.json")).get("powerPlayerMax").getAsDouble());
            assertEquals("Second", readVersionedData(new File(folder, "value.json"))
                    .getAsJsonObject("positions").get("1").getAsString());
            assertEquals(200L, readVersionedData(new File(folder, "misc.json"))
                    .getAsJsonObject("TEMP_HOMES").getAsJsonObject(player.toString()).get("mine").getAsLong());
        } finally {
            Conf.powerPlayerMax = originalPower;
            ValueData.setPosition(1, originalTag);
            MiscData.removeHome(player, "mine");
        }
    }

    @Test
    void preparedSaveIsDetachedFromLaterObjectChanges() {
        File file = temporaryDirectory.resolve("prepared.json").toFile();
        VersionedJsonFile<Map<String, String>> storage = stringMapStorage(file);
        Map<String, String> live = new HashMap<>();
        live.put("revision", "captured");

        byte[] prepared = storage.prepareSave(live);
        live.put("revision", "changed-later");
        storage.savePrepared(prepared);

        assertEquals("captured", storage.load().get("revision"));
    }

    @Test
    void secondSaveKeepsPreviousValidDocumentAsBackup() throws Exception {
        File file = temporaryDirectory.resolve("backup.json").toFile();
        VersionedJsonFile<Map<String, String>> storage = stringMapStorage(file);
        Map<String, String> first = new HashMap<>();
        first.put("revision", "one");
        storage.save(first);

        Map<String, String> second = new HashMap<>();
        second.put("revision", "two");
        storage.save(second);

        File backup = new File(file.getPath() + ".bak");

        assertEquals("two", storage.load().get("revision"));
        assertEquals("one", parse(backup).getAsJsonObject()
                .getAsJsonObject("data").get("revision").getAsString());
    }

    @Test
    void corruptLiveDocumentRecoversValidatedBackupAndQuarantinesInput() throws Exception {
        File file = temporaryDirectory.resolve("recover.json").toFile();
        VersionedJsonFile<Map<String, String>> storage = stringMapStorage(file);
        Map<String, String> first = new HashMap<>();
        first.put("revision", "safe");
        storage.save(first);

        Map<String, String> second = new HashMap<>();
        second.put("revision", "newer");
        storage.save(second);
        write(file, "{not valid json");

        Map<String, String> recovered = storage.load();

        assertEquals("safe", recovered.get("revision"));
        assertEquals("safe", storage.load().get("revision"));
        assertTrue(new File(file.getPath() + ".corrupt").isFile());
    }

    @Test
    void invalidLiveAndBackupDocumentsStopInsteadOfReturningEmptyData() throws Exception {
        File file = temporaryDirectory.resolve("unrecoverable.json").toFile();
        File backup = new File(file.getPath() + ".bak");
        write(file, "invalid-live");
        write(backup, "invalid-backup");

        assertThrows(JsonStorageException.class, () -> stringMapStorage(file).load());
    }

    @Test
    void futureFormatStopsWithoutFallingBackToOlderBackup() throws Exception {
        File file = temporaryDirectory.resolve("future.json").toFile();
        File backup = new File(file.getPath() + ".bak");
        write(file, "{\"formatVersion\":99,\"data\":{\"revision\":\"future\"}}");
        write(backup, "{\"formatVersion\":1,\"data\":{\"revision\":\"old\"}}");

        assertThrows(UnsupportedJsonFormatException.class, () -> stringMapStorage(file).load());
        assertEquals(99, parse(file).getAsJsonObject().get("formatVersion").getAsInt());
    }

    @Test
    void orderedMigrationCanAddAFieldBeforeDeserialization() throws Exception {
        File file = temporaryDirectory.resolve("migration.json").toFile();
        write(file, "{\"formatVersion\":1,\"data\":{\"name\":\"Atlas\"}}");

        Map<Integer, JsonDataMigration> migrations = new HashMap<>();
        migrations.put(1, data -> addDefaultMode(data));

        VersionedJsonFile<Map<String, String>> storage = new VersionedJsonFile<>(
                file,
                gson,
                mapType(),
                HashMap::new,
                VersionedJsonFileTest::validateMap,
                2,
                migrations
        );

        Map<String, String> loaded = storage.load();
        storage.save(loaded);

        assertEquals("safe", loaded.get("mode"));
        assertEquals(2, parse(file).getAsJsonObject().get("formatVersion").getAsInt());
    }

    @Test
    void migrationFailureStopsWithoutReturningUnmigratedData() throws Exception {
        File file = temporaryDirectory.resolve("failed-migration.json").toFile();
        write(file, "{\"formatVersion\":1,\"data\":{\"name\":\"Atlas\"}}");

        Map<Integer, JsonDataMigration> migrations = new HashMap<>();
        migrations.put(1, data -> {
            throw new IllegalArgumentException("synthetic migration failure");
        });

        VersionedJsonFile<Map<String, String>> storage = new VersionedJsonFile<>(
                file,
                gson,
                mapType(),
                HashMap::new,
                VersionedJsonFileTest::validateMap,
                2,
                migrations
        );

        assertThrows(JsonStorageException.class, storage::load);
        assertEquals(1, parse(file).getAsJsonObject().get("formatVersion").getAsInt());
    }

    @Test
    void abandonedTemporaryFileNeverReplacesValidLiveData() throws Exception {
        File file = temporaryDirectory.resolve("interrupted.json").toFile();
        VersionedJsonFile<Map<String, String>> storage = stringMapStorage(file);
        Map<String, String> data = Collections.singletonMap("revision", "live");
        storage.save(data);
        write(new File(file.getPath() + ".tmp"), "{\"revision\":\"partial\"");

        assertEquals("live", storage.load().get("revision"));
    }

    @Test
    void failedBackupWriteLeavesValidLiveAndPreviousBackupIntact() throws Exception {
        File file = temporaryDirectory.resolve("failed-backup.json").toFile();
        Path backup = temporaryDirectory.resolve("failed-backup.json.bak");
        VersionedJsonFile<Map<String, String>> storage = stringMapStorage(file);
        storage.save(Collections.singletonMap("revision", "first"));
        storage.save(Collections.singletonMap("revision", "second"));
        byte[] liveBytes = Files.readAllBytes(file.toPath());
        byte[] backupBytes = Files.readAllBytes(backup);

        Files.createDirectory(temporaryDirectory.resolve("failed-backup.json.bak.tmp"));
        assertThrows(JsonStorageException.class,
                () -> storage.save(Collections.singletonMap("revision", "third")));

        assertArrayEquals(liveBytes, Files.readAllBytes(file.toPath()));
        assertArrayEquals(backupBytes, Files.readAllBytes(backup));
        assertFalse(temporaryDirectory.resolve("failed-backup.json.corrupt").toFile().exists());
    }

    @Test
    void quarantineAloneMustNotBeReplacedWithDefaults() throws Exception {
        File file = temporaryDirectory.resolve("lost.json").toFile();
        File quarantine = temporaryDirectory.resolve("lost.json.corrupt").toFile();
        write(quarantine, "{\"revision\":\"recoverable\"}");
        VersionedJsonFile<Map<String, String>> storage = stringMapStorage(file);

        assertTrue(storage.hasStoredData());
        assertThrows(JsonStorageException.class, storage::load);
        assertThrows(JsonStorageException.class, () -> storage.save(Collections.emptyMap()));
        assertFalse(file.exists());
        assertEquals("recoverable", parse(quarantine).getAsJsonObject().get("revision").getAsString());
    }

    @Test
    void failedTemporaryWritePreservesPreviousLiveDocument() throws Exception {
        File file = temporaryDirectory.resolve("failed-write.json").toFile();
        VersionedJsonFile<Map<String, String>> storage = stringMapStorage(file);
        storage.save(Collections.singletonMap("revision", "safe"));

        Files.createDirectory(new File(file.getPath() + ".tmp").toPath());

        assertThrows(
                JsonStorageException.class,
                () -> storage.save(Collections.singletonMap("revision", "replacement"))
        );
        assertEquals("safe", storage.load().get("revision"));
    }

    private VersionedJsonFile<Map<String, String>> stringMapStorage(File file) {
        return new VersionedJsonFile<>(
                file,
                gson,
                mapType(),
                HashMap::new,
                VersionedJsonFileTest::validateMap
        );
    }

    private static java.lang.reflect.Type mapType() {
        return new com.google.gson.reflect.TypeToken<Map<String, String>>() {}.getType();
    }

    private static JsonElement addDefaultMode(JsonElement data) {
        JsonObject object = data.getAsJsonObject();
        if (!object.has("mode")) object.addProperty("mode", "safe");
        return object;
    }

    private static void validateMap(Map<String, String> data) {
        if (data.containsKey(null) || data.containsValue(null)) {
            throw new JsonStorageException("Test map contains null data");
        }
    }

    private JsonElement parse(File file) throws IOException {
        String content = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        return new JsonParser().parse(content);
    }

    private static void write(File file, String content) throws IOException {
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
    }

}
