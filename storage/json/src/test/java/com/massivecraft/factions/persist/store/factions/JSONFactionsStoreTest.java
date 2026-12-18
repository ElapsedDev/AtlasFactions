package com.massivecraft.factions.persist.store.factions;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.settings.ActivitySettings;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberStats;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.modules.coordination.Alert;
import com.massivecraft.factions.modules.coordination.Coordination;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JSONFactionsStoreTest {

    @TempDir
    Path temporaryDirectory;

    private Gson gson;

    @BeforeEach
    void setUp() {
        gson = StorageTestSupport.createGson();
    }

    @Test
    void missingFileLoadsAsEmptyMap() {
        File file = temporaryDirectory.resolve("missing-factions.json").toFile();
        JSONFactionsStore store = new JSONFactionsStore(file, gson);

        assertTrue(store.load().isEmpty());
    }

    @Test
    void factionFixtureSurvivesMigrationAndReload() throws Exception {
        File file = StorageTestSupport.copyFixture("factions.json", temporaryDirectory);
        JSONFactionsStore store = new JSONFactionsStore(file, gson);

        Map<String, Faction> factions = store.load();
        assertFixtureFaction(factions);

        store.save(factions, true);

        assertTrue(StorageTestSupport.readVersionedData(file).has("10"));
        assertFixtureFaction(store.load());
    }

    private static void assertFixtureFaction(Map<String, Faction> factions) {
        Faction faction = factions.get("10");

        assertEquals(1, factions.size());
        assertEquals("10", faction.getId());
        assertEquals("Atlas", faction.getTag());
        assertEquals("Synthetic fixture faction", faction.getDescription());
        assertEquals(2250.5, faction.getValue());
        assertEquals(750.25, faction.getBalance());
        assertEquals(75, faction.getPoints());
        assertEquals(3200, faction.getTNT());
        assertEquals(450, faction.getExp());
        assertEquals(-1, faction.getShieldStart());
        assertEquals(-1, faction.getShieldEnd());
        assertEquals(Role.RECRUIT, faction.getDefaultRole());
    }

    @Test
    void emptyLegacyOwnerSetsDoNotConsumeAnOwnedClaimAfterReload() throws Exception {
        File file = temporaryDirectory.resolve("factions.json").toFile();
        String owner = "00000000-0000-0000-0000-000000000123";
        String legacy = "{\"10\":{\"tag\":\"Atlas\",\"claimOwnership\":{\"world\":"
                + "{\"1,2\":[],\"2,3\":[\"" + owner + "\"]}}}}";
        Files.write(file.toPath(), legacy.getBytes(StandardCharsets.UTF_8));
        FLocation empty = new FLocation("world", 1, 2);
        FLocation occupied = new FLocation("world", 2, 3);
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        Map<String, Faction> factions = store.load();
        assertEquals(1, factions.get("10").getCountOfClaimsWithOwners());
        assertFalse(factions.get("10").getClaimOwnership().containsKey(empty));

        store.save(factions, true);
        Faction loaded = store.load().get("10");
        assertEquals(1, loaded.getCountOfClaimsWithOwners());
        assertTrue(loaded.getOwnerList(occupied).contains(owner));
        assertFalse(loaded.getClaimOwnership().containsKey(empty));
    }

    @Test
    void unversionedFactionMissingAddedFieldsReceivesSchemaDefaults() throws Exception {
        File file = temporaryDirectory.resolve("minimal-factions.json").toFile();
        Files.write(file.toPath(), "{\"20\":{\"tag\":\"Minimal\"}}".getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);

        Faction faction = store.load().get("20");

        assertEquals("20", faction.getId());
        assertEquals(Role.RECRUIT, faction.getDefaultRole());
        assertEquals(Conf.defaultMaxVaults, faction.getMaxVaults());
        assertEquals(-1, faction.getShieldStart());
        assertEquals(-1, faction.getShieldEnd());

        Map<String, Faction> migrated = store.load();
        store.save(migrated, false);

        Faction reloaded = store.load().get("20");
        assertEquals(Role.RECRUIT, reloaded.getDefaultRole());
        assertEquals(-1, reloaded.getShieldStart());
        assertTrue(StorageTestSupport.readVersionedData(file).has("20"));
    }

    @Test
    void namespacedFeatureDataSurvivesLoadAndSave() throws Exception {
        File file = temporaryDirectory.resolve("future-faction-data.json").toFile();
        String featureData = "{\"exampleaddon:missions\":{\"level\":3,"
                + "\"missions\":[\"capture\",\"raid\"],\"enabled\":true}}";
        String content = "{\"formatVersion\":1,\"data\":{\"10\":{\"tag\":\"Atlas\","
                + "\"featureData\":" + featureData + "}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);

        Map<String, Faction> loaded = store.load();
        store.save(loaded, true);

        JsonObject savedFaction = StorageTestSupport.readVersionedData(file).getAsJsonObject("10");
        assertEquals(new JsonParser().parse(featureData), savedFaction.get("featureData"));
    }

    @Test
    void checkTimersAndHistorySurviveRestartsAlongsideExistingFeatureData() throws Exception {
        File file = temporaryDirectory.resolve("checks.json").toFile();
        String legacy = "{\"10\":{\"tag\":\"Atlas\",\"featureData\":{\"other:flags\":[1,2]}}}";
        Files.write(file.toPath(), legacy.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        Map<String, Faction> loaded = store.load();
        JSONFaction faction = (JSONFaction) loaded.get("10");
        DefenseChecks checks = faction.getDefenseChecks();
        assertTrue(checks.isEmpty());
        String id = "eb64e1b6-4737-4b13-a425-3b4db45d2f49";
        long now = GameTime.millis();
        assertEquals(0, checks.confirm(CheckType.WALLS, id, 60000, 100, now));
        store.save(loaded, true);
        JsonObject saved = StorageTestSupport.readVersionedData(file).getAsJsonObject("10");
        assertFalse(saved.has("defenseChecks"));
        assertFalse(saved.has("DEFENSE_CHECKS"));
        JsonObject features = saved.getAsJsonObject("featureData");
        assertEquals(2, features.getAsJsonArray("other:flags").size());
        assertEquals(1, features.getAsJsonObject("atlasfactions:defense-checks").getAsJsonArray("history").size());
        DefenseChecks restored = ((JSONFaction) store.load().get("10")).getDefenseChecks();
        assertEquals(id, restored.history().get(0).getMemberId());
        assertEquals(CheckType.WALLS, restored.history().get(0).getType());
        assertEquals(50000, restored.confirm(CheckType.WALLS, id, 60000, 100, now + 10000));
        assertEquals(0, restored.confirm(CheckType.BUFFERS, id, 60000, 100, now + 10000));
        assertEquals(1, checks.history().size());
    }

    @Test
    void alertsRoundTripAlongsideUnknownFeaturesWithoutCooldownsOrLiveState() throws Exception {
        File file = temporaryDirectory.resolve("alerts.json").toFile();
        String content = "{\"10\":{\"featureData\":{\"other:quest\":4}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        Map<String, Faction> loaded = store.load();
        JSONFaction faction = (JSONFaction) loaded.get("10");
        Coordination state = faction.getCoordination();
        UUID actor = UUID.randomUUID();
        long now = GameTime.millis();
        state.claim(Permission.PANIC, actor, 60000, now);
        state.record(new Alert(Alert.Kind.ALERT, actor, "Alice", "Defend", now), 2);
        state.record(new Alert(Alert.Kind.PANIC, actor, "Alice", "", now + 1), 2);
        state.record(new Alert(Alert.Kind.RAID, null, null, "", now + 2), 2);
        store.save(loaded, true);
        JsonObject saved = StorageTestSupport.readVersionedData(file).getAsJsonObject("10");
        assertFalse(saved.has("coordination"));
        JsonObject features = saved.getAsJsonObject("featureData");
        assertEquals(4, features.get("other:quest").getAsInt());
        JsonObject panic = features.getAsJsonArray("atlasfactions:alerts").get(1).getAsJsonObject();
        assertEquals(5, panic.entrySet().size());
        assertEquals("", panic.get("message").getAsString());
        Coordination restored = ((JSONFaction) store.load().get("10")).getCoordination();
        assertEquals(state.history(10), restored.history(10));
        assertEquals(0, restored.claim(Permission.PANIC, actor, 60000, now));
    }

    @Test
    void corruptedAlertHistoryCannotBeSilentlyAcceptedOrOverwritten() throws Exception {
        File file = temporaryDirectory.resolve("invalid-alerts.json").toFile();
        String content = "{\"10\":{\"featureData\":{\"atlasfactions:alerts\":[{\"kind\":\"RAID\","
                + "\"timestamp\":100,\"message\":\"<red>injected\"}]}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        assertThrows(JsonStorageException.class, store::load);
        assertEquals(content, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    void corruptedChecksCannotSilentlyDiscardHistory() throws Exception {
        File file = temporaryDirectory.resolve("invalid-checks.json").toFile();
        String content = "{\"10\":{\"featureData\":{\"atlasfactions:defense-checks\":{\"history\":[null]}}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        assertThrows(JsonStorageException.class, store::load);
        assertEquals(content, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    void memberStatisticsRoundTripBesideOpaqueFeaturesWithoutRestoringAnOnlineSession() throws Exception {
        File file = temporaryDirectory.resolve("activity.json").toFile();
        String content = "{\"formatVersion\":1,\"data\":{\"10\":{\"tag\":\"Atlas\","
                + "\"featureData\":{\"exampleaddon:quest\":{\"stage\":2}}}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        Map<String, Faction> loaded = store.load();
        JSONFaction faction = (JSONFaction) loaded.get("10");
        ActivitySettings settings = new ActivitySettings();
        String member = "eb64e1b6-4737-4b13-a425-3b4db45d2f49";
        MemberStats stats = new MemberStats(settings);
        long now = GameTime.millis();
        stats.start(settings, now - 1000);
        stats.record(settings, now, ActivityMetric.MONEY_IN, 1.25);
        faction.getMemberStats().put(member, stats);
        store.save(loaded, true);

        JsonObject saved = StorageTestSupport.readVersionedData(file).getAsJsonObject("10");
        assertFalse(saved.has("memberStats"));
        assertFalse(saved.has("MEMBER_STATS"));
        JsonObject features = saved.getAsJsonObject("featureData");
        assertEquals(2, features.getAsJsonObject("exampleaddon:quest").get("stage").getAsInt());
        JsonObject entry = features.getAsJsonObject("atlasfactions:member-stats").getAsJsonObject(member);
        assertFalse(entry.has("session"));
        assertFalse(entry.has("since"));
        long elapsed = entry.getAsJsonObject("total").get("playtime").getAsLong();
        assertTrue(elapsed >= 1000);

        JSONFaction reloaded = (JSONFaction) store.load().get("10");
        MemberStats restored = reloaded.getMemberStats().get(member);
        assertEquals(elapsed, restored.snapshot(settings, now + 60000, ActivityPeriod.SEASON)
                .get("playtime").longValueExact());
        MemberStats copy = restored.copy(now + 60000);
        restored.record(settings, now + 60000, ActivityMetric.MONEY_IN, 3);
        assertEquals("1.25", copy.snapshot(settings, now + 60000, ActivityPeriod.SEASON).get("money-in").toPlainString());
    }

    @Test
    void invalidMemberTotalsFailValidationWithoutRewritingTheFile() throws Exception {
        File file = temporaryDirectory.resolve("invalid-activity.json").toFile();
        String content = "{\"formatVersion\":1,\"data\":{\"10\":{\"featureData\":{"
                + "\"atlasfactions:member-stats\":{\"eb64e1b6-4737-4b13-a425-3b4db45d2f49\":{"
                + "\"season\":\"one\",\"total\":{\"kills\":-1}}}}}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        assertThrows(JsonStorageException.class, store::load);
        assertEquals(content, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    void retiredDisguiseValueSurvivesLoadAndSaveForDowngrades() throws Exception {
        File file = temporaryDirectory.resolve("retired-disguise-data.json").toFile();
        String content = "{\"formatVersion\":1,\"data\":{\"10\":{\"tag\":\"Atlas\","
                + "\"disguiseType\":\"CREEPER\"}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);

        Map<String, Faction> loaded = store.load();

        assertEquals("CREEPER", loaded.get("10").getDisguiseType());

        store.save(loaded, true);

        JsonObject savedFaction = StorageTestSupport.readVersionedData(file).getAsJsonObject("10");
        assertEquals("CREEPER", savedFaction.get("disguiseType").getAsString());
    }

    @Test
    void invalidFactionDocumentNeverLoadsAsEmptyData() throws Exception {
        File file = temporaryDirectory.resolve("invalid-factions.json").toFile();
        Files.write(file.toPath(), "{invalid".getBytes(StandardCharsets.UTF_8));

        assertThrows(JsonStorageException.class, () -> new JSONFactionsStore(file, gson).load());
    }
}
