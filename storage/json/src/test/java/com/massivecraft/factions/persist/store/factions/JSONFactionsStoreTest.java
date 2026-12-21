package com.massivecraft.factions.persist.store.factions;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.settings.ActivitySettings;
import com.massivecraft.factions.config.settings.DutySettings;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.config.settings.RecruitmentSettings;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberStats;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.modules.competition.RaidReports;
import com.massivecraft.factions.modules.coordination.Alert;
import com.massivecraft.factions.modules.duties.Duty;
import com.massivecraft.factions.modules.duties.DutyBoard;
import com.massivecraft.factions.modules.coordination.Coordination;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.progression.PerkSelection;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.persist.MemoryFactions;
import com.massivecraft.factions.persist.store.StorageTestSupport;
import com.massivecraft.factions.persist.store.fplayers.JSONFPlayer;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void concurrentInvitationsRetainEveryPlayerAndInviterThroughSave() throws Exception {
        JSONFaction team = new JSONFaction("8");
        JSONFPlayer inviter = new JSONFPlayer();
        inviter.setName("Alice");
        int workers = 4;
        int perWorker = 500;
        CyclicBarrier ready = new CyclicBarrier(workers);
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        ArrayList<Future<Void>> results = new ArrayList<>();
        try {
            for (int worker = 0; worker < workers; worker++) {
                int offset = worker * perWorker;
                results.add(pool.submit(() -> {
                    JSONFPlayer[] targets = new JSONFPlayer[perWorker];
                    for (int i = 0; i < perWorker; i++) {
                        targets[i] = new JSONFPlayer();
                        targets[i].setId(new UUID(0, offset + i).toString());
                        targets[i].setName("Target" + (offset + i));
                    }
                    ready.await(5, TimeUnit.SECONDS);
                    for (JSONFPlayer target : targets) team.invite(target, inviter);
                    return null;
                }));
            }
            for (Future<Void> result : results) result.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(workers * perWorker, team.getInvites().size());
        assertEquals(workers * perWorker, team.getInviteLogs().size());
        JSONFactionsStore store = new JSONFactionsStore(temporaryDirectory.resolve("team.json").toFile(), gson);
        store.save(Collections.singletonMap(team.getId(), team), true);
        JSONFaction restored = (JSONFaction) store.load().get(team.getId());
        assertEquals(team.getInvites(), restored.getInvites());
        assertEquals(team.getInviteLogs(), restored.getInviteLogs());

        JSONFaction captured = team.snapshotForSave(gson, GameTime.millis());
        JSONFPlayer later = new JSONFPlayer();
        later.setId(new UUID(0, workers * perWorker).toString());
        later.setName("Later");
        team.invite(later, inviter);
        assertFalse(captured.isInvited(later));
        assertFalse(captured.getInviteLogs().containsKey("Later"));
    }

    @Test
    void missionProgressIsDetachedAtTheSameTimeAsDutyProgress() {
        JSONFaction team = new JSONFaction("7");
        Mission mission = new Mission(MissionType.EXP_GAINED, 3, Collections.singletonList("reward"), "gather");
        team.setMissionType(mission.getType());
        team.setMissionStatus(mission);
        String member = UUID.randomUUID().toString();
        DutyBoard board = team.getDuties();
        board.assign(new DutyBoard.Plan("", Collections.singletonList(member), Duty.Kind.MISSIONS,
                Duty.Priority.HIGH, "Gather", 0, 5, 3, 0), new DutySettings(), 1000);
        JSONFaction snapshot = team.captureForSave();
        mission.increment(1);
        board.credit(member, Duty.Kind.MISSIONS, 1, 2000);
        team.prepareSnapshot(snapshot, gson, 2000);
        mission.increment(1);
        board.credit(member, Duty.Kind.MISSIONS, 1, 3000);
        assertEquals(1, snapshot.getDuties().find(1).getProgress());
        assertEquals(1, snapshot.getMissionStatus().getCurrentStatus());
        JSONFactionsStore store = new JSONFactionsStore(temporaryDirectory.resolve("missions.json").toFile(), gson);
        store.save(Collections.singletonMap("7", snapshot), true);
        JSONFaction restored = (JSONFaction) store.load().get("7");
        assertEquals(1, restored.getMissionStatus().getCurrentStatus());
        assertEquals(1, restored.getDuties().find(1).getProgress());
        assertEquals(MissionType.EXP_GAINED, restored.getMissionType());
        assertEquals(Collections.singletonList("reward"), restored.getMissionStatus().getCommands());

        JSONFaction finished = team.captureForSave();
        team.setMissionType(null);
        team.setMissionStatus(null);
        board.credit(member, Duty.Kind.MISSIONS, 1, 4000);
        team.prepareSnapshot(finished, gson, 4000);
        assertNull(finished.getMissionStatus());
        assertNull(finished.getMissionType());
        assertEquals(Duty.State.DONE, finished.getDuties().find(1).state(4000));
    }

    @Test
    void deliveredInactivityNoticeSurvivesRestartEvenWithoutAssignments() {
        File file = temporaryDirectory.resolve("inactivity.json").toFile();
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        JSONFaction team = new JSONFaction("7");
        DutyBoard board = team.getDuties();
        long now = GameTime.millis();
        long next = now + TimeUnit.DAYS.toMillis(1);
        long batch = board.pollInactivity(now);
        assertTrue(board.acknowledgeInactivity(batch, now));
        store.save(Collections.singletonMap("7", team), true);
        JSONFaction restored = (JSONFaction) store.load().get("7");
        DutyBoard after = restored.getDuties();
        assertEquals(0, after.pollInactivity(next - 1));
        assertFalse(after.acknowledgeInactivity(batch, now));
        assertTrue(after.pollInactivity(next) > 0);
        store.save(Collections.singletonMap("7", restored), true);
        DutyBoard retry = ((JSONFaction) store.load().get("7")).getDuties();
        assertTrue(retry.pollInactivity(next + 1) > 0);
    }

    @Test
    void aClockCorrectionCannotMakeAnApprovedDutyPreventTheNextFactionSave() {
        File file = temporaryDirectory.resolve("clock-correction.json").toFile();
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        JSONFaction team = new JSONFaction("7");
        String member = UUID.randomUUID().toString();
        String officer = UUID.randomUUID().toString();
        DutyBoard board = team.getDuties();
        assertEquals(1, board.assign(new DutyBoard.Plan("", Collections.singletonList(member),
                Duty.Kind.MANUAL, Duty.Priority.HIGH, "Repair", 0, 5, 1, 0), new DutySettings(), 1000));
        assertTrue(board.act(board.find(1), DutyBoard.Action.SUBMIT, member, false, 5000));
        boolean early = board.act(board.find(1), DutyBoard.Action.APPROVE, officer, true, 4999);
        store.save(Collections.singletonMap("7", team), true);
        assertFalse(early);
        JSONFaction restored = (JSONFaction) store.load().get("7");
        DutyBoard pending = restored.getDuties();
        assertEquals(Duty.State.REVIEW, pending.find(1).state(5000));
        assertTrue(pending.act(pending.find(1), DutyBoard.Action.APPROVE, officer, true, 5000));
        store.save(Collections.singletonMap("7", restored), true);
        DutyBoard approved = ((JSONFaction) store.load().get("7")).getDuties();
        assertEquals(5000, approved.find(1).getCompleted());
        assertFalse(approved.act(approved.find(1), DutyBoard.Action.APPROVE, officer, true, 5001));
    }

    @Test
    void dutiesRetainGroupOrderSubmissionsAndCompletionMarkersAcrossRestarts() throws Exception {
        File file = temporaryDirectory.resolve("duties.json").toFile();
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        JSONFaction team = new JSONFaction("7");
        String member = UUID.randomUUID().toString();
        String reviewer = UUID.randomUUID().toString();
        DutyBoard board = team.getDuties();
        assertTrue(board.setGroup("watch", Collections.singletonList(member)));
        assertEquals(1, board.assign(new DutyBoard.Plan("watch", board.group("watch"),
                Duty.Kind.MANUAL, Duty.Priority.NORMAL, "Repair", 0, 2, 1, 0), new DutySettings(), 1000));
        assertTrue(board.act(board.find(1), DutyBoard.Action.SUBMIT, member, false, 2000));
        JSONFaction snapshot = team.snapshotForSave(gson, 3000);
        assertTrue(board.act(board.find(1), DutyBoard.Action.APPROVE, reviewer, true, 4000));
        assertEquals(Duty.State.REVIEW, snapshot.getDuties().find(1).state(5000));
        store.save(Collections.singletonMap("7", team), true);
        DutyBoard restored = ((JSONFaction) store.load().get("7")).getDuties();
        assertEquals(Collections.singletonList(member), restored.group("watch"));
        assertEquals(Duty.State.DONE, restored.find(1).state(5000));
        assertFalse(restored.act(restored.find(1), DutyBoard.Action.APPROVE, reviewer, true, 6000));

        JsonObject json = StorageTestSupport.readVersionedData(file);
        JsonObject saved = json.getAsJsonObject("7").getAsJsonObject("featureData").getAsJsonObject("atlasfactions:duties");
        assertEquals(3, saved.entrySet().size());
        assertFalse(saved.has("nextInactivity"));
        assertTrue(restored.pollInactivity(5000) > 0);
        JsonObject row = saved.getAsJsonArray("entries").get(0).getAsJsonObject();
        for (Map.Entry<String, JsonElement> field : new ArrayList<>(row.entrySet())) {
            row.remove(field.getKey());
            Files.write(file.toPath(), json.toString().getBytes(StandardCharsets.UTF_8));
            assertThrows(JsonStorageException.class, store::load, field.getKey());
            row.add(field.getKey(), field.getValue());
        }
        saved.addProperty("nextInactivity", -1);
        Files.write(file.toPath(), json.toString().getBytes(StandardCharsets.UTF_8));
        assertThrows(JsonStorageException.class, store::load);
        saved.addProperty("nextInactivity", "5000");
        Files.write(file.toPath(), json.toString().getBytes(StandardCharsets.UTF_8));
        assertThrows(JsonStorageException.class, store::load);
    }

    @Test
    void recruitmentListingAndModerationSurviveJsonSavesWithoutChangingOpenMembership() {
        File file = temporaryDirectory.resolve("recruitment.json").toFile();
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        JSONFaction team = new JSONFaction("7");
        RecruitmentSettings rules = new RecruitmentSettings();
        assertTrue(team.getRecruitment().edit(rules, "role", "PvPer"));
        assertTrue(team.getRecruitment().publish(rules, 1000, 0, 0));
        store.save(Collections.singletonMap("7", team), true);
        JSONFaction restored = (JSONFaction) store.load().get("7");
        assertTrue(restored.getRecruitment().visible(2000));
        assertEquals(team.getOpen(), restored.getOpen());
        restored.getRecruitment().moderate(true);
        store.save(Collections.singletonMap("7", restored), true);
        JSONFaction blocked = (JSONFaction) store.load().get("7");
        assertTrue(blocked.getRecruitment().isBlocked());
        assertFalse(blocked.getRecruitment().visible(3000));
    }

    @Test
    void raidEndingDuringBaseSerializationCannotSplitLinksAndReports() throws Exception {
        File file = temporaryDirectory.resolve("raid-save.json").toFile();
        JSONFactionsStore store = new JSONFactionsStore(file, gson) {
            @Override
            public Faction create(String id) {
                return new SavingFaction(id);
            }
        };
        MemoryFactions factions = new MemoryFactions(store);
        SavingFaction defender = (SavingFaction) factions.createFaction();
        Faction attacker = factions.createFaction();
        defender.startEncounter(attacker);
        CompletableFuture<Void> readingRegion = new CompletableFuture<>();
        CompletableFuture<Void> ended = new CompletableFuture<>();
        defender.onRegionRead = () -> {
            assertFalse(Thread.holdsLock(factions));
            readingRegion.complete(null);
            ended.join();
        };
        CompletableFuture<Void> save = CompletableFuture.runAsync(() -> factions.save(true));
        try {
            readingRegion.get(5, TimeUnit.SECONDS);
            synchronized (factions) {
                defender.finishEncounter(attacker);
            }
        } finally {
            ended.complete(null);
        }
        save.get(5, TimeUnit.SECONDS);
        Map<String, Faction> restored = store.load();
        JSONFaction saved = (JSONFaction) restored.get(defender.getId());
        Faction other = restored.get(attacker.getId());
        assertTrue(saved.isRaidTimerActive());
        assertEquals(other.getId(), saved.getRaiderID());
        assertNotNull(saved.getRaidReports().current(other, saved));
        assertTrue(saved.getRaidReports().recent(1).isEmpty());
        assertTrue(other.isCurrentlyRaiding());
        assertEquals(saved.getId(), other.getRaideeID());

        defender.onRegionRead = null;
        factions.save(true);
        restored = store.load();
        saved = (JSONFaction) restored.get(defender.getId());
        assertFalse(saved.isRaidTimerActive());
        assertFalse(restored.get(attacker.getId()).isCurrentlyRaiding());
        assertEquals(1, saved.getRaidReports().recent(1).size());
    }

    private static final class SavingFaction extends JSONFaction {
        private transient Runnable onRegionRead;

        SavingFaction(String id) {
            super(id);
        }

        @Override
        public Region getBaseRegion() {
            if (onRegionRead != null) onRegionRead.run();
            return super.getBaseRegion();
        }

        void startEncounter(Faction attacker) {
            raidTimerActive = true;
            raidTimerStart = GameTime.millis();
            raiderID = attacker.getId();
            raidReports.start(attacker, this, raidTimerStart, 100);
            attacker.setRaiding(this);
            attacker.setCurrentlyRaiding(true);
        }

        void finishEncounter(Faction attacker) {
            raidTimerActive = false;
            raidTimerStart = 0;
            raiderID = null;
            raidReports.finish(attacker, this, GameTime.millis(), 0, -1, new RaidSettings());
            attacker.setCurrentlyRaiding(false);
        }
    }

    @Test
    void missingReportAndParticipantFieldsCannotBecomeDefaultValues() throws Exception {
        File file = temporaryDirectory.resolve("damaged-reports.json").toFile();
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        JSONFaction team = new JSONFaction("10");
        JSONFaction other = new JSONFaction("11");
        long now = GameTime.millis();
        UUID player = UUID.randomUUID();
        RaidReports reports = team.getRaidReports();
        reports.start(other, team, now, 100);
        reports.hit(other, team, player, now, 10);
        reports.finish(other, team, now, 0, -1, new RaidSettings());
        reports.start(other, team, now + 1, 100);
        reports.hit(other, team, player, now + 1, 10);
        store.save(Collections.singletonMap("10", team), true);
        byte[] backup = Files.readAllBytes(file.toPath());
        JsonObject data = StorageTestSupport.readVersionedData(file);
        JsonObject stored = data.getAsJsonObject("10").getAsJsonObject("featureData")
                .getAsJsonObject(JSONFactionsStore.RAID_REPORTS);
        JsonObject active = stored.getAsJsonObject("active");
        JsonObject finished = stored.getAsJsonArray("history").get(0).getAsJsonObject();
        for (JsonObject row : new JsonObject[]{active, finished}) {
            JsonObject member = row.getAsJsonObject("participants").getAsJsonObject(player.toString());
            for (JsonObject object : new JsonObject[]{row, member}) {
                for (Map.Entry<String, JsonElement> entry : new ArrayList<>(object.entrySet())) {
                    object.remove(entry.getKey());
                    String damaged = data.toString();
                    Files.write(file.toPath(), damaged.getBytes(StandardCharsets.UTF_8));
                    assertThrows(JsonStorageException.class, store::load, entry.getKey());
                    assertEquals(damaged, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
                    object.add(entry.getKey(), entry.getValue());
                }
            }
        }
        Files.write(temporaryDirectory.resolve("damaged-reports.json.bak"), backup);
        finished.remove("hits");
        Files.write(file.toPath(), data.toString().getBytes(StandardCharsets.UTF_8));
        JSONFaction recovered = (JSONFaction) store.load().get("10");
        assertEquals(1, recovered.getRaidReports().recent(1).get(0).getHits());
        assertEquals(1, recovered.getRaidReports().current(other, recovered).getParticipants().get(player).getHits());
    }

    @Test
    void competitionRecordsRoundTripWithoutChangingUnusedFactionData() throws Exception {
        File file = StorageTestSupport.copyFixture("factions.json", temporaryDirectory);
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        Map<String, Faction> factions = store.load();
        JSONFaction team = (JSONFaction) factions.get("10");
        JSONFaction other = new JSONFaction("11");
        other.setTag("Grove");
        UUID member = UUID.randomUUID();
        long now = GameTime.millis();
        team.getTopHistory().record(now, 100, 2, 0, 2);
        team.getTopHistory().record(now + 1, 500, 1, 0, 2);
        team.getTopHistory().record(now + 2, 350, 1, 1, 2);
        team.getRaidReports().start(other, team, now, 500);
        team.getRaidReports().hit(other, team, member, now, 2);
        JSONFaction before = team.snapshotForSave(gson, now);
        team.getRaidReports().confirm(other, team, now + 3);
        store.save(factions, true);
        JSONFaction restored = (JSONFaction) store.load().get("10");
        assertEquals(2, restored.getTopHistory().recent(10).size());
        assertEquals(500, restored.getTopHistory().summary(2700).getPeak());
        assertEquals(1, restored.getTopHistory().summary(2700).getLeadMillis());
        RaidReports.Report active = restored.getRaidReports().current(other, restored);
        assertEquals(1, active.getParticipants().get(member).getHits());
        assertEquals(now + 3, active.getBreach());
        before.normalizeAfterLoad(gson);
        assertEquals(0, before.getRaidReports().current(other, before).getBreach());
        restored.getRaidReports().finish(other, restored, now + 4, now + 3, 300, new RaidSettings());
        factions.put("10", restored);
        store.save(factions, true);
        JSONFaction completed = (JSONFaction) store.load().get("10");
        assertNull(completed.getRaidReports().current(other, completed));
        assertEquals("breached", completed.getRaidReports().recent(10).get(0).getResult());
        assertFixtureFaction(store.load());
    }

    @Test
    void damagedCompetitionDataCannotSilentlyResetARecordOrInventZeroValue() throws Exception {
        File file = temporaryDirectory.resolve("invalid-competition.json").toFile();
        for (String entry : new String[]{
                "\"raid-reports\":{\"history\":[null]}",
                "\"top-history\":{\"samples\":[{\"time\":1,\"rank\":1}],\"peak\":50,\"leadMillis\":0}"}) {
            String content = "{\"10\":{\"featureData\":{\"atlasfactions:" + entry.substring(1) + "}}}";
            Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
            JSONFactionsStore store = new JSONFactionsStore(file, gson);
            assertThrows(JsonStorageException.class, store::load);
            assertEquals(content, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
        }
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
    void progressionSurvivesLegacyMigrationWithoutReplayingRewardsOrClearingLimits() throws Exception {
        File file = temporaryDirectory.resolve("progress.json").toFile();
        String legacy = "{\"10\":{\"tag\":\"Atlas\",\"featureData\":{\"other:flags\":[1,2]}}}";
        Files.write(file.toPath(), legacy.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        Map<String, Faction> loaded = store.load();
        JSONFaction faction = (JSONFaction) loaded.get("10");
        assertTrue(faction.getProgress().isEmpty());
        store.save(loaded, true);
        assertFalse(StorageTestSupport.readVersionedData(file).getAsJsonObject("10")
                .getAsJsonObject("featureData").has("atlasfactions:progression"));
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("enabled: true\nlevels-enabled: true\nquests-enabled: true\nseason: winter\n"
                + "level-role: recruit\nquest-role: recruit\nrepeat-victim-seconds: 3600\n"
                + "streak-bonus-xp: 1\nstreak-bonus-limit: 2\n"
                + "sources:\n  - {source: enemy-kills, xp: 5, daily-limit: 2, cooldown-seconds: 10}\n"
                + "levels:\n  - {name: First, xp: 15, points: 2}\n"
                + "quests:\n  - {id: win, name: Win, period: daily, source: enemy-kills, "
                + "target: 1, minimum-level: 0, xp: 10, points: 3}\n");
        ProgressionSettings rules = new ProgressionSettings(config);
        String id = UUID.randomUUID().toString();
        String victim = UUID.randomUUID().toString();
        long now = 1735732800000L;
        FactionProgress progress = faction.getProgress();
        JSONFaction before = faction.snapshotForSave(gson, now);
        FactionProgress.Award award = progress.contribute(rules, ProgressSource.ENEMY_KILLS, id, 1, victim, now);
        faction.addPoints(award.getPoints());
        assertEquals(0, before.getPoints());
        assertTrue(before.getProgress().isEmpty());
        assertFalse(gson.toJsonTree(before).getAsJsonObject().getAsJsonObject("featureData").has("atlasfactions:progression"));
        store.save(loaded, true);
        JsonObject saved = StorageTestSupport.readVersionedData(file).getAsJsonObject("10");
        assertFalse(saved.has("progress"));
        assertEquals(2, saved.getAsJsonObject("featureData").getAsJsonArray("other:flags").size());
        JsonObject history = saved.getAsJsonObject("featureData").getAsJsonObject("atlasfactions:progression");
        assertFalse(history.has("achievements"));
        assertFalse(history.has("perks"));
        assertEquals(15, saved.getAsJsonObject("featureData").getAsJsonObject("atlasfactions:progression")
                .get("xp").getAsInt());
        JSONFaction restored = (JSONFaction) store.load().get("10");
        assertEquals(5, restored.getPoints());
        FactionProgress next = restored.getProgress();
        assertEquals(progress.view(rules, id, now), next.view(rules, id, now));
        config.loadFromString(config.saveToString().replace("target: 1", "target: 5")
                .replace("xp: 10", "xp: 30").replace("points: 3", "points: 9"));
        ProgressionSettings changed = new ProgressionSettings(config);
        FactionProgress.Objective paid = next.view(changed, id, now).getObjectives().get(0);
        assertEquals(1, paid.getTarget());
        assertEquals(10, paid.getRewardXp());
        assertEquals(3, paid.getRewardPoints());
        assertEquals(5, next.view(changed, id, now + 86400000L).getObjectives().get(0).getTarget());
        String other = UUID.randomUUID().toString();
        assertNull(next.contribute(rules, ProgressSource.ENEMY_KILLS, id, 1, other, now + 1000));
        assertNull(next.contribute(rules, ProgressSource.ENEMY_KILLS, id, 1, victim, now + 20000));
        assertEquals(15, next.totalXp(rules));
        assertNull(next.contribute(rules, ProgressSource.ENEMY_KILLS, id, 1, other, now + 20000));
        assertEquals(20, next.totalXp(rules));
        assertEquals(15, progress.totalXp(rules));
    }

    @Test
    void achievementsAndPerkCooldownSurviveSnapshotsAndRejectLostMarkers() throws Exception {
        File file = temporaryDirectory.resolve("rewards.json").toFile();
        Files.write(file.toPath(), "{\"10\":{\"tag\":\"Atlas\"}}".getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        Map<String, Faction> loaded = store.load();
        JSONFaction faction = (JSONFaction) loaded.get("10");
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("enabled: true\nlevels-enabled: true\nquests-enabled: false\nseason: winter\n"
                + "level-role: recruit\nquest-role: recruit\nrepeat-victim-seconds: 0\n"
                + "streak-bonus-xp: 0\nstreak-bonus-limit: 0\nquests: []\n"
                + "sources:\n  - {source: fish, xp: 5, daily-limit: 20, cooldown-seconds: 0}\n"
                + "levels:\n  - {name: First, xp: 10, points: 2}\n"
                + "achievements:\n  enabled: true\n  entries:\n"
                + "    - {id: catch, name: Catch, tier: Gold, source: fish, target: 2, xp: 5, points: 3, permanent: true}\n"
                + "perks:\n  enabled: true\n  slots: [0, 1]\n  entries:\n"
                + "    - {id: swift, name: Swift, category: Travel, effect: travel, minimum-level: 1, bonus: 20}\n");
        ProgressionSettings rules = new ProgressionSettings(config);
        long now = 1735732800000L;
        String id = UUID.randomUUID().toString();
        FactionProgress progress = faction.getProgress();
        assertNull(progress.contribute(rules, ProgressSource.FISH, id, 1, null, now));
        JSONFaction snapshot = faction.snapshotForSave(gson, now);
        faction.addPoints(progress.contribute(rules, ProgressSource.FISH, id, 1, null, now).getPoints());
        assertEquals(PerkSelection.Result.ACTIVATED, progress.changePerk(rules, "swift", now, false));
        assertEquals(1, snapshot.getProgress().view(rules, id, now).getAchievements().get(0).getProgress());
        store.save(loaded, true);
        JSONFaction restored = (JSONFaction) store.load().get("10");
        FactionProgress next = restored.getProgress();
        assertEquals(5, restored.getPoints());
        assertEquals(progress.view(rules, id, now), next.view(rules, id, now));
        assertTrue(next.view(rules, id, now).getPerks().getChoices().get(0).isActive());
        assertEquals(PerkSelection.Result.COOLDOWN, next.changePerk(rules, null, now + 1, false));
        assertNull(next.contribute(rules, ProgressSource.FISH, id, 1, null, now + 1));
        assertEquals(20, next.totalXp(rules));

        JsonObject data = StorageTestSupport.readVersionedData(file);
        JsonObject history = data.getAsJsonObject("10").getAsJsonObject("featureData")
                .getAsJsonObject("atlasfactions:progression");
        JsonObject achievement = history.getAsJsonObject("achievements").getAsJsonObject("catch");
        achievement.remove("completedAt");
        File damaged = temporaryDirectory.resolve("damaged.json").toFile();
        Files.write(damaged.toPath(), gson.toJson(data).getBytes(StandardCharsets.UTF_8));
        assertThrows(JsonStorageException.class, new JSONFactionsStore(damaged, gson)::load);
        achievement.addProperty("completedAt", now);
        history.getAsJsonObject("perks").remove("nextChange");
        Files.write(damaged.toPath(), gson.toJson(data).getBytes(StandardCharsets.UTF_8));
        assertThrows(JsonStorageException.class, new JSONFactionsStore(damaged, gson)::load);
    }

    @Test
    void missingCompletionFlagCannotTurnAPaidQuestBackIntoAnActiveOne() throws Exception {
        File file = temporaryDirectory.resolve("missing-completion.json").toFile();
        String id = UUID.randomUUID().toString();
        String content = "{\"10\":{\"featureData\":{\"atlasfactions:progression\":{\"season\":\"winter\","
                + "\"xp\":40,\"rewardedLevel\":0,\"members\":{\"" + id + "\":{\"xp\":15,\"sources\":{}}},"
                + "\"victims\":{},\"windows\":{\"watch\":{\"start\":20089,\"streak\":1,\"progress\":3,"
                + "\"contributions\":{\"" + id + "\":3}}}}}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        assertThrows(JsonStorageException.class, store::load);
        assertEquals(content, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));

        String valid = content.replace("\"streak\":1", "\"complete\":true,\"streak\":1");
        String malformed = valid.replace("\"complete\":true", "\"complete\":\"yes\"");
        Files.write(file.toPath(), malformed.getBytes(StandardCharsets.UTF_8));
        Files.write(temporaryDirectory.resolve("missing-completion.json.bak"), valid.getBytes(StandardCharsets.UTF_8));
        JSONFaction recovered = (JSONFaction) store.load().get("10");
        assertTrue(recovered.getProgress().isValid());
        assertEquals(valid, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
    }

    @Test
    void invalidQuestCreditCannotSilentlyResetCompletionHistory() throws Exception {
        File file = temporaryDirectory.resolve("bad-progress.json").toFile();
        String content = "{\"10\":{\"featureData\":{\"atlasfactions:progression\":{\"season\":\"winter\","
                + "\"xp\":40,\"rewardedLevel\":0,\"members\":{},\"victims\":{},"
                + "\"windows\":{\"watch\":{\"start\":20000,\"complete\":true,\"streak\":1,\"progress\":3,"
                + "\"contributions\":{}}}}}}}";
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        JSONFactionsStore store = new JSONFactionsStore(file, gson);
        assertThrows(JsonStorageException.class, store::load);
        assertEquals(content, new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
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
