package com.massivecraft.factions.persist.store.factions;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.MemberStats;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.storage.json.JsonTreeCopier;
import com.massivecraft.factions.structure.Role;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static com.massivecraft.factions.persist.store.factions.JSONFactionsStore.MEMBER_STATS;

public class JSONFaction extends MemoryFaction {

    private JsonObject featureData = new JsonObject();

    public JSONFaction(MemoryFaction arg0) {
        super(arg0);
        long now = GameTime.millis();
        arg0.getMemberStats().forEach((id, stats) -> getMemberStats().put(id, stats.copy(now)));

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

    void snapshotMemberStats(Gson gson, long now) {
        if (getMemberStats().isEmpty()) return;
        // An entity thread may still be recording events while a global save takes its snapshot.
        JsonObject members = new JsonObject();
        getMemberStats().forEach((id, stats) -> members.add(id, gson.toJsonTree(stats.copy(now))));
        featureData.add(MEMBER_STATS, members);
    }

    void normalizeAfterLoad(Gson gson) {
        if (featureData == null) featureData = new JsonObject();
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
        if (fplayers == null) fplayers = new HashSet<FPlayer>();
        if (alts == null) alts = new HashSet<FPlayer>();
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
