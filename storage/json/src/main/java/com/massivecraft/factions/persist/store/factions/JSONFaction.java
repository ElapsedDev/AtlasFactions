package com.massivecraft.factions.persist.store.factions;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.MemberStats;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.modules.coordination.Alert;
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

public class JSONFaction extends MemoryFaction {

    private JsonObject featureData = new JsonObject();

    public JSONFaction(MemoryFaction arg0) {
        super(arg0);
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

    void snapshotActivity(Gson gson, long now) {
        // Capture the check and its member credit together. Serialize outside the lock.
        Map<String, MemberStats> members = new HashMap<>();
        DefenseChecks checks;
        synchronized (defenseChecks) {
            checks = defenseChecks.isEmpty() ? null : defenseChecks.copy();
            getMemberStats().forEach((id, stats) -> members.put(id, stats.copy(now)));
        }
        if (checks != null) featureData.add(DEFENSE_CHECKS, gson.toJsonTree(checks));
        List<Alert> alerts = coordination.history(Alert.MAX_HISTORY);
        if (!alerts.isEmpty()) featureData.add(ALERTS, gson.toJsonTree(alerts));
        if (!members.isEmpty()) featureData.add(MEMBER_STATS, gson.toJsonTree(members));
    }

    void normalizeAfterLoad(Gson gson) {
        if (featureData == null) featureData = new JsonObject();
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
