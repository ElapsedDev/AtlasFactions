package com.massivecraft.factions.databases.engine;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.databases.MiscData;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.storage.json.JsonStorageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static com.massivecraft.factions.persist.store.StorageTestSupport.readVersionedData;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PersistTest {

    @TempDir
    Path directory;

    private Persist open() {
        return new Persist(directory.toFile(), Logger.getAnonymousLogger(), "Faction Chest");
    }

    @Test
    void repeatedSavesPreserveLiveSettingsAndOnlyExplicitLoadAppliesStoredSettings() throws Exception {
        double previousMax = Conf.powerPlayerMax;
        List<String> aliases = Conf.baseCommandAliases;
        try (Persist persist = open()) {
            Conf.powerPlayerMax = 80;
            persist.save(new Conf());
            Conf.powerPlayerMax = 120;
            persist.save(new Conf());
            assertEquals(120, Conf.powerPlayerMax);
            assertSame(aliases, Conf.baseCommandAliases);
            persist.save(new Conf());
            assertEquals(120, readVersionedData(persist.getFile("conf")).get("powerPlayerMax").getAsDouble());

            Conf.powerPlayerMax = 10;
            persist.loadOrSaveDefault(new Conf(), Conf.class, "conf");
            assertEquals(120, Conf.powerPlayerMax);
        } finally {
            Conf.powerPlayerMax = previousMax;
            Conf.baseCommandAliases = aliases;
        }
    }

    @Test
    void malformedSettingsCannotApplyAnEarlierField() throws Exception {
        double previousMax = Conf.powerPlayerMax;
        try (Persist persist = open()) {
            String invalid = "{\"powerPlayerMax\":12,\"lineClaimLimit\":\"invalid\"}";
            Files.write(persist.getFile("conf").toPath(), invalid.getBytes(StandardCharsets.UTF_8));

            assertThrows(JsonStorageException.class, () -> persist.load(Conf.class));
            assertEquals(previousMax, Conf.powerPlayerMax);
        } finally {
            Conf.powerPlayerMax = previousMax;
        }
    }

    @Test
    void recoveringPartialBackupDoesNotLeakSettingsFromInvalidLiveFile() throws Exception {
        double previousMax = Conf.powerPlayerMax;
        int previousLimit = Conf.lineClaimLimit;
        try (Persist persist = open()) {
            String invalid = "{\"powerPlayerMax\":12,\"lineClaimLimit\":\"invalid\"}";
            Files.write(persist.getFile("conf").toPath(), invalid.getBytes(StandardCharsets.UTF_8));
            Files.write(directory.resolve("conf.json.bak"), "{\"lineClaimLimit\":25}".getBytes(StandardCharsets.UTF_8));

            persist.loadOrSaveDefault(new Conf(), Conf.class);
            assertEquals(previousMax, Conf.powerPlayerMax);
            assertEquals(25, Conf.lineClaimLimit);
        } finally {
            Conf.powerPlayerMax = previousMax;
            Conf.lineClaimLimit = previousLimit;
        }
    }

    @Test
    void savingHomeTimestampsTwiceKeepsTheLatestValueInMemoryAndOnDisk() throws Exception {
        UUID player = UUID.randomUUID();
        try (Persist persist = open()) {
            MiscData.markHome(player, "mine", 100L);
            persist.save(new MiscData(), "misc");
            MiscData.markHome(player, "mine", 200L);
            persist.save(new MiscData(), "misc");
            assertEquals(200L, MiscData.getHomeDetectedAt(player, "mine"));
            assertEquals(200L, readVersionedData(persist.getFile("misc")).getAsJsonObject("TEMP_HOMES")
                    .getAsJsonObject(player.toString()).get("mine").getAsLong());

            MiscData.removeHome(player, "mine");
            persist.load(MiscData.class, "misc");
            assertEquals(200L, MiscData.getHomeDetectedAt(player, "mine"));
        } finally {
            MiscData.removeHome(player, "mine");
        }
    }

    @Test
    void queuedSavePersistsTheSnapshotWithoutOverwritingNewerRankings() throws Exception {
        String previous = ValueData.getPosition(1);
        try {
            try (Persist persist = open()) {
                ValueData.setPosition(1, "Old");
                persist.save(new ValueData(), "value");
                ValueData.setPosition(1, "New");
                persist.save(new ValueData(), "value", false);
                ValueData.setPosition(1, "Later");
            }

            assertEquals("Later", ValueData.getPosition(1));
            try (Persist restarted = open()) {
                assertEquals("New", readVersionedData(restarted.getFile("value"))
                        .getAsJsonObject("positions").get("1").getAsString());
                restarted.load(ValueData.class, "value");
                assertEquals("New", ValueData.getPosition(1));
                ValueData.setPosition(1, "Latest");
                restarted.save(new ValueData(), "value");
                assertEquals("Latest", ValueData.getPosition(1));
            }
        } finally {
            ValueData.setPosition(1, previous);
        }
    }
}
