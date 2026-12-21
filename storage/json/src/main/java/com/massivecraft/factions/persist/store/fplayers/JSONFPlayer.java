package com.massivecraft.factions.persist.store.fplayers;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.massivecraft.factions.gateway.PortalApproval;
import com.massivecraft.factions.modules.recruitment.Candidate;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.structure.FactionChatMode;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.storage.json.JsonTreeCopier;
import org.bukkit.Color;

import java.util.HashMap;
import java.util.HashSet;

/**
 * Serializable player object for players.json.
 * This is NOT a store. It is runtime data that Gson can persist.
 */
public class JSONFPlayer extends MemoryFPlayer implements Cloneable {

    private static final transient String PORTAL = "atlasfactions:portal";
    private static final transient String RECRUITMENT = "atlasfactions:recruitment";

    private JsonObject featureData = new JsonObject();

    public JSONFPlayer() {
    }

    public JSONFPlayer(MemoryFPlayer other) {
        super(other);

        if (other instanceof JSONFPlayer) {
            JsonObject source = ((JSONFPlayer) other).featureData;
            this.featureData = source == null
                    ? new JsonObject()
                    : JsonTreeCopier.copy(source).getAsJsonObject();
        }
    }

    public JSONFPlayer(String id) {
        super(id);
    }

    JSONFPlayer snapshotForSave(Gson gson) {
        // Leave live feature data untouched while preparing the ordered JSON write.
        try {
            JSONFPlayer snapshot;
            Candidate saved;
            PortalApproval approval = portalApproval;
            synchronized (candidate) {
                if (candidate.empty() && approval == null && featureData != null
                        && !featureData.has(RECRUITMENT) && !featureData.has(PORTAL)) return this;
                snapshot = (JSONFPlayer) super.clone();
                saved = candidate.copy();
            }
            snapshot.featureData = featureData == null ? new JsonObject() : JsonTreeCopier.copy(featureData).getAsJsonObject();
            snapshot.featureData.remove(PORTAL);
            if (approval != null) snapshot.featureData.add(PORTAL, gson.toJsonTree(approval));
            snapshot.featureData.remove(RECRUITMENT);
            if (!saved.empty()) snapshot.featureData.add(RECRUITMENT, gson.toJsonTree(saved));
            return snapshot;
        } catch (CloneNotSupportedException impossible) {
            throw new AssertionError(impossible);
        }
    }

    void normalizeAfterLoad(Gson gson) {
        if (featureData != null && featureData.has(RECRUITMENT)) {
            JsonObject saved = featureData.getAsJsonObject(RECRUITMENT);
            candidate = gson.fromJson(saved, Candidate.class);
            if (!saved.has("history") || !saved.has("profile") || !saved.getAsJsonObject("profile").has("blocked")
                    || candidate == null || !candidate.valid()) {
                throw new JsonStorageException("Invalid recruitment data for player " + getId());
            }
            if (factionId != null && !"0".equals(factionId)) candidate.withdrawAll();
        }
        if (featureData == null) featureData = new JsonObject();
        if (factionId == null || factionId.trim().isEmpty()) factionId = "0";
        if (title == null) title = "";
        if (enteringPasswordWarp == null) enteringPasswordWarp = "";
        if (settings == null) settings = new HashMap<>();
        if (ignored == null) ignored = new HashSet<>();
        if (role == null) role = Role.NORMAL;
        if (featureData.has(PORTAL)) {
            PortalApproval approval = readPortal(featureData.remove(PORTAL), gson);
            if (approval != null && !isAlt && !"0".equals(factionId)) {
                setPortalApproval(role == Role.LEADER ? approval : approval.withoutLeadership());
                // VersionedJsonFile serializes the normalized copy again during save validation.
                if (portalApproval != null) featureData.add(PORTAL, gson.toJsonTree(portalApproval));
            }
        }
        if (chatMode == null) chatMode = FactionChatMode.PUBLIC;
        if (lastStoodAt == null) lastStoodAt = new FLocation();
        if (flyParticle == null) flyParticle = Color.fromRGB(0, 255, 0);
        if (mapHeight < 1) mapHeight = Conf.mapHeight;

        for (SettingsMenu.FactionSettings setting : SettingsMenu.FactionSettings.values()) {
            settings.putIfAbsent(setting.name(), false);
        }
    }

    private static PortalApproval readPortal(JsonElement value, Gson gson) {
        // Malformed optional grants must never authorize an action or prevent player data from loading.
        if (!value.isJsonObject()) return null;
        JsonObject source = value.getAsJsonObject();
        JsonElement binding = source.get("binding");
        if (binding == null || !binding.isJsonPrimitive() || !binding.getAsJsonPrimitive().isString()
                || !binding.getAsString().matches("[A-Za-z0-9_-]{43}")) return null;
        for (String key : new String[]{"publicProfile", "publicFaction", "chat", "description", "open", "permissions",
                "serverChat"}) {
            if ("serverChat".equals(key) && !source.has(key)) continue;
            JsonElement flag = source.get(key);
            if (flag == null || !flag.isJsonPrimitive() || !flag.getAsJsonPrimitive().isBoolean()) return null;
        }
        return gson.fromJson(source, PortalApproval.class);
    }

    @Override
    public void remove() {
        FPlayers.getInstance().remove(getId());
    }

    @Override
    public boolean shouldBeSaved() {
        return !candidate.empty() || this.hasFaction()
                || (this.getPowerRounded() != this.getPowerMaxRounded()
                && this.getPowerRounded() != (int) Math.round(Conf.powerPlayerStarting));
    }
}
