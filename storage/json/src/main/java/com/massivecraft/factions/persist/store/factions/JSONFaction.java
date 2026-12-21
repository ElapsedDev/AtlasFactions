package com.massivecraft.factions.persist.store.factions;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.MemberStats;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.modules.competition.RaidReports;
import com.massivecraft.factions.modules.competition.TopHistory;
import com.massivecraft.factions.modules.coordination.Alert;
import com.massivecraft.factions.modules.progression.FactionProgress;
import com.massivecraft.factions.modules.duties.DutyBoard;
import com.massivecraft.factions.modules.recruitment.Listing;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.storage.json.JsonTreeCopier;
import com.massivecraft.factions.structure.Role;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static com.massivecraft.factions.persist.store.factions.JSONFactionsStore.ALERTS;
import static com.massivecraft.factions.persist.store.factions.JSONFactionsStore.DEFENSE_CHECKS;
import static com.massivecraft.factions.persist.store.factions.JSONFactionsStore.MEMBER_STATS;
import static com.massivecraft.factions.persist.store.factions.JSONFactionsStore.PROGRESSION;
import static com.massivecraft.factions.persist.store.factions.JSONFactionsStore.RAID_REPORTS;
import static com.massivecraft.factions.persist.store.factions.JSONFactionsStore.TOP_HISTORY;

public class JSONFaction extends MemoryFaction implements Cloneable {

    private static final transient String DUTIES = "atlasfactions:duties";
    private static final transient String RECRUITMENT = "atlasfactions:recruitment";
    private JsonObject featureData = new JsonObject();

    // The live reference is volatile and excluded by the persistence Gson. Keep the original wire name.
    @SerializedName("baseRegion")
    private JsonElement savedBaseRegion;

    public JSONFaction(MemoryFaction arg0) {
        super(arg0);
        progress = arg0.getProgress().copy();
        topHistory = arg0.getTopHistory().copy();
        raidReports = arg0.getRaidReports().copy();
        duties = arg0.getDuties().copy();
        recruitment = arg0.getRecruitment().copy();
        coordination.restore(arg0.getCoordination().history(Alert.MAX_HISTORY));
        long now = GameTime.millis();
        synchronized (arg0.getDefenseChecks()) {
            defenseChecks = arg0.getDefenseChecks().copy();
            arg0.getMemberStats().forEach((id, stats) -> getMemberStats().put(id, stats.copy(now)));
        }

        if (arg0 instanceof JSONFaction) {
            JsonObject source = ((JSONFaction) arg0).featureData;
            this.featureData = source == null
                    ? new JsonObject()
                    : JsonTreeCopier.copy(source).getAsJsonObject();
        }
    }

    public JSONFaction() {
    }

    public JSONFaction(String id) {
        super(id);
    }

    JSONFaction snapshotForSave(Gson gson, long now) {
        JSONFaction snapshot = captureForSave();
        prepareSnapshot(snapshot, gson, now);
        return snapshot;
    }

    JSONFaction captureForSave() {
        // The migration constructor resets permissions, so it cannot be used for save snapshots.
        try {
            JSONFaction snapshot = (JSONFaction) super.clone();
            snapshot.raidReports = raidReports.copy();
            return snapshot;
        } catch (CloneNotSupportedException impossible) {
            throw new AssertionError(impossible);
        }
    }

    void prepareSnapshot(JSONFaction snapshot, Gson gson, long now) {
        // Pin points, duty completions and earned rewards together outside the registry lock.
        Map<String, MemberStats> members = new HashMap<>();
        synchronized (this) {
            snapshot.points = points;
            snapshot.tnt = tnt;
            snapshot.progress = progress.copy();
            snapshot.duties = duties.copy();
            snapshot.missionType = missionType;
            snapshot.missionStatus = missionStatus == null ? null : missionStatus.copy();
            synchronized (defenseChecks) {
                snapshot.defenseChecks = defenseChecks.copy();
                getMemberStats().forEach((id, stats) -> members.put(id, stats.copy(now)));
            }
            snapshot.invites = new HashSet<>(invites);
            snapshot.altinvites = new HashSet<>(altinvites);
            snapshot.inviteLogs = new LinkedHashMap<>(inviteLogs);
            snapshot.bans = new HashSet<>(bans);
        }
        snapshot.savedBaseRegion = null;
        Region region = snapshot.getBaseRegion();
        if (region != null) {
            synchronized (region) {
                snapshot.savedBaseRegion = gson.toJsonTree(region);
            }
        }
        snapshot.featureData = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : featureData.entrySet()) {
            snapshot.featureData.add(entry.getKey(), entry.getValue());
        }
        snapshot.featureData.remove(DUTIES);
        if (!snapshot.duties.empty()) {
            JsonObject saved = gson.toJsonTree(snapshot.duties).getAsJsonObject();
            // Preserve the original board shape until an inactivity notice has been delivered.
            if (saved.get("nextInactivity").getAsLong() == 0) saved.remove("nextInactivity");
            snapshot.featureData.add(DUTIES, saved);
        }
        snapshot.featureData.remove(RECRUITMENT);
        Listing listing = recruitment.copy();
        if (!listing.empty()) snapshot.featureData.add(RECRUITMENT, gson.toJsonTree(listing));
        snapshot.featureData.remove(RAID_REPORTS);
        snapshot.featureData.remove(TOP_HISTORY);
        if (!snapshot.raidReports.isEmpty()) snapshot.featureData.add(RAID_REPORTS, gson.toJsonTree(snapshot.raidReports));
        if (!topHistory.isEmpty()) snapshot.featureData.add(TOP_HISTORY, gson.toJsonTree(topHistory.copy()));
        snapshot.snapshotActivity(gson, members);
    }

    private void snapshotActivity(Gson gson, Map<String, MemberStats> members) {
        if (!defenseChecks.isEmpty()) featureData.add(DEFENSE_CHECKS, gson.toJsonTree(defenseChecks));
        if (!progress.isEmpty()) {
            JsonObject history = gson.toJsonTree(progress).getAsJsonObject();
            // Persistence uses serializeNulls. Preserve the original shape until each optional feature is used.
            if (history.has("achievements") && history.get("achievements").isJsonNull()) history.remove("achievements");
            if (history.has("perks") && history.get("perks").isJsonNull()) history.remove("perks");
            featureData.add(PROGRESSION, history);
        }
        List<Alert> alerts = coordination.history(Alert.MAX_HISTORY);
        if (!alerts.isEmpty()) featureData.add(ALERTS, gson.toJsonTree(alerts));
        if (!members.isEmpty()) featureData.add(MEMBER_STATS, gson.toJsonTree(members));
    }

    // Gson supplies primitive defaults and empty maps for missing fields. Never treat a lost
    // payout marker as an unpaid quest, or a lost map as a fresh season.
    private static boolean hasProgressHistory(JsonElement value) {
        if (!value.isJsonObject()) return false;
        JsonObject history = value.getAsJsonObject();
        if (!number(history, "xp") || !number(history, "rewardedLevel")
                || !history.has("members") || !history.get("members").isJsonObject()
                || !history.has("victims") || !history.get("victims").isJsonObject()
                || !history.has("windows") || !history.get("windows").isJsonObject()) return false;
        if (history.has("perks")) {
            if (!history.get("perks").isJsonObject()) return false;
            JsonObject perks = history.getAsJsonObject("perks");
            if (!number(perks, "nextChange") || !perks.has("selected") || !perks.get("selected").isJsonArray()) return false;
            for (JsonElement id : perks.getAsJsonArray("selected")) {
                if (!id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString()) return false;
            }
        }
        if (history.has("achievements")) {
            if (!history.get("achievements").isJsonObject()) return false;
            for (Map.Entry<String, JsonElement> entry : history.getAsJsonObject("achievements").entrySet()) {
                if (!entry.getValue().isJsonObject()) return false;
                JsonObject saved = entry.getValue().getAsJsonObject();
                JsonElement permanent = saved.get("permanent");
                if (permanent == null || !permanent.isJsonPrimitive() || !permanent.getAsJsonPrimitive().isBoolean()
                        || !number(saved, "completedAt") || !number(saved, "progress") || !number(saved, "target")
                        || !number(saved, "rewardXp") || !number(saved, "rewardPoints")
                        || !saved.has("contributions") || !saved.get("contributions").isJsonObject()) return false;
            }
        }
        for (Map.Entry<String, JsonElement> entry : history.getAsJsonObject("windows").entrySet()) {
            if (!entry.getValue().isJsonObject()) return false;
            JsonObject window = entry.getValue().getAsJsonObject();
            JsonElement complete = window.get("complete");
            if (complete == null || !complete.isJsonPrimitive() || !complete.getAsJsonPrimitive().isBoolean()
                    || !number(window, "start") || !number(window, "streak") || !number(window, "progress")) return false;
            // Earlier windows have no saved target or rewards. Accept that shape as a unit.
            if (window.has("target") || window.has("rewardXp") || window.has("rewardPoints")) {
                if (!number(window, "target") || !number(window, "rewardXp") || !number(window, "rewardPoints")) return false;
            }
        }
        return true;
    }

    private static boolean hasRaidHistory(JsonElement value) {
        if (!value.isJsonObject()) return false;
        JsonObject reports = value.getAsJsonObject();
        JsonElement active = reports.get("active");
        if (active != null && !active.isJsonNull() && !hasRaidReport(active)) return false;
        JsonElement history = reports.get("history");
        if (history == null || !history.isJsonArray()) return false;
        for (JsonElement report : history.getAsJsonArray()) {
            if (!hasRaidReport(report)) return false;
        }
        return true;
    }

    // A missing counter must not deserialize as zero, or a missing participant map as empty.
    private static boolean hasRaidReport(JsonElement value) {
        if (!value.isJsonObject()) return false;
        JsonObject report = value.getAsJsonObject();
        for (String key : Arrays.asList("attackerId", "defenderId", "attacker", "defender", "result")) {
            JsonElement field = report.get(key);
            if (field == null || !field.isJsonPrimitive() || !field.getAsJsonPrimitive().isString()) return false;
        }
        for (String key : Arrays.asList("started", "lastHit", "lastKill", "breach", "ended", "opening",
                "closing", "hits", "attackerKills", "defenderKills")) {
            if (!number(report, key)) return false;
        }
        JsonElement participants = report.get("participants");
        if (!flag(report, "truncated") || participants == null || !participants.isJsonObject()) return false;
        for (Map.Entry<String, JsonElement> entry : participants.getAsJsonObject().entrySet()) {
            if (!entry.getValue().isJsonObject()) return false;
            JsonObject member = entry.getValue().getAsJsonObject();
            if (!flag(member, "attacker") || !number(member, "hits")
                    || !number(member, "kills") || !number(member, "deaths")) return false;
        }
        return true;
    }

    private static boolean hasDutyHistory(JsonElement value) {
        if (!value.isJsonObject()) return false;
        JsonObject saved = value.getAsJsonObject();
        if (saved.has("nextInactivity") && !number(saved, "nextInactivity")) return false;
        if (!number(saved, "sequence") || !saved.has("groups") || !saved.get("groups").isJsonObject()
                || !saved.has("entries") || !saved.get("entries").isJsonArray()) return false;
        for (JsonElement entry : saved.getAsJsonArray("entries")) {
            if (!entry.isJsonObject()) return false;
            JsonObject row = entry.getAsJsonObject();
            if (!number(row, "id") || !number(row, "start") || !number(row, "due") || !number(row, "goal")
                    || !number(row, "progress") || !number(row, "submitted") || !number(row, "completed")) return false;
            for (String key : Arrays.asList("member", "group", "kind", "priority", "title")) {
                if (!row.has(key) || !row.get(key).isJsonPrimitive() || !row.getAsJsonPrimitive(key).isString()) return false;
            }
        }
        return true;
    }

    private static boolean flag(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean();
    }

    private static boolean number(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber();
    }

    private void validateBaseRegion() {
        if (savedBaseRegion == null || savedBaseRegion.isJsonNull()) return;
        JsonElement claims = savedBaseRegion.isJsonObject() ? savedBaseRegion.getAsJsonObject().get("claims") : null;
        if (claims == null || !claims.isJsonArray()) {
            throw new JsonStorageException("Invalid base region for faction " + getId());
        }
        for (JsonElement claim : claims.getAsJsonArray()) {
            if (!claim.isJsonObject() || !validChunk(claim.getAsJsonObject())) {
                throw new JsonStorageException("Invalid base region chunk for faction " + getId());
            }
        }
    }

    private static boolean validChunk(JsonObject chunk) {
        JsonElement world = chunk.get("world");
        if (world == null || !world.isJsonPrimitive() || !world.getAsJsonPrimitive().isString()
                || world.getAsString().trim().isEmpty()) return false;
        return validCoordinate(chunk, "x") && validCoordinate(chunk, "z");
    }

    private static boolean validCoordinate(JsonObject chunk, String key) {
        if (!number(chunk, key)) return false;
        try {
            chunk.get(key).getAsBigDecimal().intValueExact();
            return true;
        } catch (ArithmeticException | NumberFormatException invalid) {
            return false;
        }
    }

    void restoreBaseRegion(Gson gson) {
        if (savedBaseRegion == null) return;
        setBaseRegion(gson.fromJson(savedBaseRegion, Region.class));
        savedBaseRegion = null;
    }

    void normalizeAfterLoad(Gson gson) {
        validateBaseRegion();
        if (featureData == null) featureData = new JsonObject();
        if (featureData.has(DUTIES)) {
            JsonElement saved = featureData.get(DUTIES);
            duties = hasDutyHistory(saved) ? gson.fromJson(saved, DutyBoard.class) : null;
            if (duties == null || !duties.valid()) {
                throw new JsonStorageException("Invalid duty board for faction " + getId());
            }
        }
        if (featureData.has(RECRUITMENT)) {
            JsonObject saved = featureData.getAsJsonObject(RECRUITMENT);
            recruitment = gson.fromJson(saved, Listing.class);
            if (!saved.has("blocked") || !saved.has("roles") || !saved.has("expires")
                    || recruitment == null || !recruitment.valid()) {
                throw new JsonStorageException("Invalid recruitment listing for faction " + getId());
            }
        }
        if (featureData.has(TOP_HISTORY)) {
            JsonObject history = featureData.getAsJsonObject(TOP_HISTORY);
            if (!number(history, "peak") || !number(history, "leadMillis") || !history.has("samples")
                    || !history.get("samples").isJsonArray()) {
                throw new JsonStorageException("Incomplete standings for faction " + getId());
            }
            for (JsonElement row : history.getAsJsonArray("samples")) {
                if (!row.isJsonObject() || !number(row.getAsJsonObject(), "score")) {
                    throw new JsonStorageException("Incomplete scan for faction " + getId());
                }
            }
            topHistory = gson.fromJson(history, TopHistory.class);
            if (topHistory == null || !topHistory.isValid()) {
                throw new JsonStorageException("Invalid standings for faction " + getId());
            }
        }
        if (featureData.has(RAID_REPORTS)) {
            JsonElement history = featureData.get(RAID_REPORTS);
            if (!hasRaidHistory(history)) {
                throw new JsonStorageException("Incomplete raid reports for faction " + getId());
            }
            raidReports = gson.fromJson(history, RaidReports.class);
            if (raidReports == null || !raidReports.isValid()) {
                throw new JsonStorageException("Invalid raid reports for faction " + getId());
            }
        }
        if (featureData.has(PROGRESSION)) {
            JsonElement history = featureData.get(PROGRESSION);
            if (!hasProgressHistory(history)) {
                throw new JsonStorageException("Incomplete progression for faction " + getId());
            }
            FactionProgress saved = gson.fromJson(history, FactionProgress.class);
            if (saved == null || !saved.isValid()) {
                throw new JsonStorageException("Invalid progression for faction " + getId());
            }
            progress = saved;
        }
        if (featureData.has(ALERTS)) {
            Alert[] saved = gson.fromJson(featureData.get(ALERTS), Alert[].class);
            if (saved == null) throw new JsonStorageException("Invalid alerts for faction " + getId());
            try {
                coordination.restore(Arrays.asList(saved));
            } catch (IllegalArgumentException invalid) {
                throw new JsonStorageException("Invalid alerts for faction " + getId(), invalid);
            }
        }
        if (featureData.has(DEFENSE_CHECKS)) {
            DefenseChecks saved = gson.fromJson(featureData.get(DEFENSE_CHECKS), DefenseChecks.class);
            if (saved == null || !saved.isValid()) {
                throw new JsonStorageException("Invalid defense checks for faction " + getId());
            }
            defenseChecks = saved;
        }
        if (featureData.has(MEMBER_STATS)) {
            JsonObject members = featureData.getAsJsonObject(MEMBER_STATS);
            for (Map.Entry<String, JsonElement> entry : members.entrySet()) {
                MemberStats stats = gson.fromJson(entry.getValue(), MemberStats.class);
                String id = entry.getKey();
                if (!UUID.fromString(id).toString().equals(id) || stats == null || !stats.isValid()) {
                    throw new JsonStorageException("Invalid member statistics for faction " + getId());
                }
                getMemberStats().put(id, stats);
            }
        }
        if (tag == null) tag = "???";
        if (description == null) description = TL.GENERIC_DEFAULTDESCRIPTION.toString();
        if (defaultRole == null) defaultRole = Role.RECRUIT;
        if (announcements == null) announcements = new HashMap<>();
        if (rules == null) rules = new HashMap<>();
        if (upgrades == null) upgrades = new HashMap<>();
        if (relationWish == null) relationWish = new HashMap<>();
        if (claimOwnership == null) {
            claimOwnership = new ConcurrentHashMap<FLocation, java.util.Set<String>>();
        }
        if (permissions == null) permissions = new HashMap<>();
        if (warps == null) warps = new ConcurrentHashMap<>();
        if (inviteLogs == null) inviteLogs = new LinkedHashMap<>();
        if (roster == null) roster = new HashMap<>();
        if (fplayers == null) fplayers = ConcurrentHashMap.newKeySet();
        if (alts == null) alts = ConcurrentHashMap.newKeySet();
        if (altinvites == null) altinvites = new HashSet<>();
        if (invites == null) invites = new HashSet<>();
        if (bans == null) bans = new HashSet<>();
        if (strikes == null) strikes = new HashSet<>();

        for (UpgradeType upgrade : UpgradeType.values()) {
            upgrades.putIfAbsent(upgrade.name(), 0);
        }
    }

    @Override
    public void setDefaultPerms() {

    }
}
