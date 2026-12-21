package com.massivecraft.factions.persist.store.fplayers;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.config.settings.RecruitmentSettings;
import com.massivecraft.factions.gateway.PortalApproval;
import com.massivecraft.factions.modules.recruitment.Application;
import com.massivecraft.factions.modules.recruitment.Candidate;
import com.massivecraft.factions.persist.MemoryFPlayers;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import com.massivecraft.factions.persist.store.factions.JSONFaction;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.structure.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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

    @ParameterizedTest
    @ValueSource(strings = {"negative-date", "oversized-tag", "empty-tag"})
    void invalidImportedMetadataCannotEvictHistoryOrPreventPlayerSaves(String invalid) {
        JSONFPlayersStore store = new JSONFPlayersStore(temporaryDirectory.resolve("players.json").toFile(), gson);
        JSONFPlayer player = new JSONFPlayer(PLAYER_ID);
        JSONFaction team = new JSONFaction("legacy:ember");
        team.setTag("Ember");
        RecruitmentSettings rules = new RecruitmentSettings();
        Candidate candidate = player.getCandidate();
        List<String> answers = Arrays.asList("Builder", "Daily");
        long now = 1000;
        for (int i = 0; i < rules.getHistoryLimit(); i++) {
            assertTrue(candidate.submit(team, rules, answers, now));
            Application pending = candidate.pending(Application.key(team), now);
            assertTrue(candidate.review(pending, Application.Status.DECLINED, "", now));
            now += rules.getApplyCooldown() * 1000L;
        }
        List<Application> previous = candidate.history();
        if (invalid.equals("negative-date")) team.setFoundedDate(-1);
        else team.setTag(invalid.equals("empty-tag") ? "" : String.join("", Collections.nCopies(257, "X")));
        boolean submitted = candidate.submit(team, rules, answers, now);

        Map<String, FPlayer> players = new HashMap<>();
        players.put(PLAYER_ID, player);
        String other = "00000000-0000-0000-0000-000000000002";
        players.put(other, new JSONFPlayer(other));
        store.save(players, true);
        Map<String, FPlayer> loaded = store.load();
        assertFalse(submitted);
        assertEquals(players.keySet(), loaded.keySet());
        assertEquals(previous, candidate.history());
        assertEquals(previous, ((JSONFPlayer) loaded.get(PLAYER_ID)).getCandidate().history());
    }

    @Test
    void importedFactionKeysSurviveWholePlayerFileValidation() {
        JSONFPlayersStore store = new JSONFPlayersStore(temporaryDirectory.resolve("players.json").toFile(), gson);
        JSONFPlayer player = new JSONFPlayer(PLAYER_ID);
        JSONFaction team = new JSONFaction("legacy:ember");
        team.setTag("Ember");
        assertTrue(player.getCandidate().submit(team, new RecruitmentSettings(), Arrays.asList("Builder", "Daily"), 1000));
        Map<String, FPlayer> players = new HashMap<>();
        players.put(PLAYER_ID, player);
        String other = "00000000-0000-0000-0000-000000000002";
        players.put(other, new JSONFPlayer(other));
        store.save(players, true);
        Map<String, FPlayer> loaded = store.load();
        assertEquals(players.keySet(), loaded.keySet());
        Candidate restored = ((JSONFPlayer) loaded.get(PLAYER_ID)).getCandidate();
        Application entry = restored.pending(Application.key(team), 2000);
        assertNotNull(entry);
        assertEquals("legacy:ember", entry.factionId());
        assertEquals("Ember", entry.getTag());
    }

    @Test
    void privateAnswersListingAndRecruiterNotesSurviveRestartWithTheirOriginalDeadline() throws Exception {
        File file = temporaryDirectory.resolve("players.json").toFile();
        JSONFPlayersStore store = new JSONFPlayersStore(file, gson);
        RecruitmentSettings rules = new RecruitmentSettings();
        JSONFPlayer player = new JSONFPlayer(PLAYER_ID);
        player.setName("River");
        JSONFaction faction = new JSONFaction("12");
        faction.setTag("Sky");
        Candidate candidate = player.getCandidate();
        assertTrue(candidate.profile().edit(rules, "role", "Base Builder"));
        assertTrue(candidate.profile().publish(rules, 1000, 0, 0));
        assertTrue(candidate.submit(faction, rules, Arrays.asList("Builder", "Weekends"), 2000));
        Application first = candidate.history().get(0);
        assertTrue(candidate.review(first, Application.Status.SHORTLISTED, "Interview", 3000));
        Map<String, FPlayer> players = new HashMap<>();
        players.put(PLAYER_ID, player);
        store.save(players, true);
        MemoryFPlayers restored = new MemoryFPlayers(new JSONFPlayersStore(file, gson));
        Candidate saved = restored.recruitment().find("River").getCandidate();
        assertTrue(saved.profile().visible(4000));
        Application entry = saved.history().get(0);
        assertEquals("Interview", entry.getNote());
        assertEquals("Weekends", entry.getAnswers().get(1));
        assertEquals(Application.Status.SHORTLISTED, entry.state(4000));
        assertEquals(Application.Status.EXPIRED, entry.state(first.getExpires()));
        store.save(players, true);
        String original = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        Files.write(file.toPath(), original.replace("Interview", "<bad>").getBytes(StandardCharsets.UTF_8));
        JSONFPlayer recovered = (JSONFPlayer) store.load().get(PLAYER_ID);
        assertEquals("Interview", recovered.getCandidate().history().get(0).getNote());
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
    void portalConsentSurvivesValidationCopyAndExplicitRemoval() throws Exception {
        File file = temporaryDirectory.resolve("players.json").toFile();
        String content = "{\"formatVersion\":1,\"data\":{\"" + PLAYER_ID
                + "\":{\"factionId\":\"42\",\"role\":\"LEADER\",\"featureData\":{\"other:setting\":7}}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFPlayersStore store = new JSONFPlayersStore(file, gson);
        JSONFPlayer leader = (JSONFPlayer) store.load().get(PLAYER_ID);
        assertNull(leader.getPortalApproval());
        String binding = String.join("", Collections.nCopies(43, "a"));
        leader.setPortalApproval(new PortalApproval(binding, true, true, true, true, false, true, true));
        store.save(Collections.singletonMap(PLAYER_ID, new JSONFPlayer(leader)), true);
        JSONFPlayer restored = (JSONFPlayer) store.load().get(PLAYER_ID);
        PortalApproval approval = restored.getPortalApproval();
        assertEquals(binding, approval.getBinding());
        assertTrue(approval.isPublicProfile() && approval.isPublicFaction() && approval.isChat());
        assertTrue(approval.isPermissions() && approval.isDescription());
        assertFalse(approval.isOpen());
        assertTrue(approval.isServerChat());
        JsonObject legacy = StorageTestSupport.readVersionedData(file);
        JsonObject flags = legacy.getAsJsonObject(PLAYER_ID).getAsJsonObject("featureData")
                .getAsJsonObject("atlasfactions:portal");
        flags.remove("serverChat");
        Files.write(file.toPath(), gson.toJson(legacy).getBytes(StandardCharsets.UTF_8));
        PortalApproval old = ((JSONFPlayer) store.load().get(PLAYER_ID)).getPortalApproval();
        assertTrue(old.isChat());
        assertFalse(old.isServerChat());
        flags.addProperty("serverChat", "true");
        Files.write(file.toPath(), gson.toJson(legacy).getBytes(StandardCharsets.UTF_8));
        assertNull(((JSONFPlayer) store.load().get(PLAYER_ID)).getPortalApproval());
        restored.setPortalApproval(null);
        store.save(Collections.singletonMap(PLAYER_ID, restored), true);
        assertNull(((JSONFPlayer) store.load().get(PLAYER_ID)).getPortalApproval());
        JsonObject features = StorageTestSupport.readVersionedData(file).getAsJsonObject(PLAYER_ID).getAsJsonObject("featureData");
        assertEquals(7, features.get("other:setting").getAsInt());
        assertFalse(features.has("atlasfactions:portal"));
    }

    @Test
    void malformedApprovalCannotEnableControlsOrPreventLoading() throws Exception {
        File file = temporaryDirectory.resolve("players.json").toFile();
        JsonObject approval = gson.toJsonTree(new PortalApproval(String.join("", Collections.nCopies(43, "a")),
                true, true, true, true, true, true)).getAsJsonObject();
        approval.addProperty("open", "true");
        String content = "{\"formatVersion\":1,\"data\":{\"" + PLAYER_ID
                + "\":{\"factionId\":\"42\",\"role\":\"LEADER\",\"featureData\":{\"atlasfactions:portal\":" + approval + "}}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFPlayersStore store = new JSONFPlayersStore(file, gson);
        assertNull(((JSONFPlayer) store.load().get(PLAYER_ID)).getPortalApproval());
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
