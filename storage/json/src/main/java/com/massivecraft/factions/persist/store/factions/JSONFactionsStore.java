package com.massivecraft.factions.persist.store.factions;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.storage.json.JsonDataMigration;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.storage.json.OrderedJsonWriter;
import com.massivecraft.factions.storage.json.VersionedJsonFile;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.TL;

import java.io.File;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class JSONFactionsStore implements FactionsStore {

    static final String MEMBER_STATS = "atlasfactions:member-stats";
    static final String DEFENSE_CHECKS = "atlasfactions:defense-checks";
    static final String ALERTS = "atlasfactions:alerts";
    static final String TOP_HISTORY = "atlasfactions:top-history";
    static final String RAID_REPORTS = "atlasfactions:raid-reports";
    static final String PROGRESSION = "atlasfactions:progression";
    private static final Type TYPE = new TypeToken<Map<String, JSONFaction>>() {}.getType();

    private final String fileKey;
    private final Gson gson;
    private final OrderedJsonWriter writer;
    private final VersionedJsonFile<Map<String, JSONFaction>> storage;

    public JSONFactionsStore(File file, Gson gson) {
        this(file, gson, null);
    }

    public JSONFactionsStore(File file, Gson gson, OrderedJsonWriter writer) {
        Map<Integer, JsonDataMigration> migrations = Collections.singletonMap(
                0,
                JSONFactionsStore::migrateUnversioned
        );

        this.fileKey = file.getAbsolutePath();
        this.gson = gson;
        this.writer = writer;
        this.storage = new VersionedJsonFile<>(
                file,
                gson,
                TYPE,
                HashMap::new,
                this::normalizeAndValidate,
                VersionedJsonFile.CURRENT_FORMAT_VERSION,
                migrations
        );
    }

    @Override
    public Faction create(String id) {
        return new JSONFaction(id);
    }

    @Override
    public Map<String, Faction> load() {
        Map<String, JSONFaction> factions = storage.load();
        // Save validation reserializes the normalized document. Consume the snapshot only on a real load.
        for (JSONFaction faction : factions.values()) faction.restoreBaseRegion(gson);
        return new HashMap<>(factions);
    }

    @Override
    public void saveLive(Factions registry, boolean sync) {
        Map<String, JSONFaction> sources = new HashMap<>();
        Map<String, JSONFaction> out = new HashMap<>();
        // Both links and both reports must describe the same side of a raid transition.
        synchronized (registry) {
            for (Faction faction : registry.getAllFactions()) {
                JSONFaction source = (JSONFaction) faction;
                sources.put(source.getId(), source);
                out.put(source.getId(), source.captureForSave());
            }
        }
        long now = GameTime.millis();
        out.forEach((id, snapshot) -> sources.get(id).prepareSnapshot(snapshot, gson, now));
        savePrepared(storage.prepareSave(out), sync);
    }

    @Override
    public void save(Map<String, Faction> data, boolean sync) {
        Map<String, JSONFaction> out = new HashMap<>();
        long now = GameTime.millis();
        for (Map.Entry<String, Faction> e : data.entrySet()) {
            JSONFaction faction = (JSONFaction) e.getValue();
            out.put(e.getKey(), faction == null ? null : faction.snapshotForSave(gson, now));
        }

        savePrepared(storage.prepareSave(out), sync);
    }

    @Override
    public String name() {
        return "factions.json";
    }

    private void normalizeAndValidate(Map<String, JSONFaction> data) {
        for (Map.Entry<String, JSONFaction> entry : data.entrySet()) {
            String id = entry.getKey();
            JSONFaction faction = entry.getValue();

            if (id == null || id.trim().isEmpty()) {
                throw new JsonStorageException("Faction storage contains an empty faction id");
            }

            if (faction == null) {
                throw new JsonStorageException("Faction storage contains null faction data for " + id);
            }

            faction.setId(id);
            faction.normalizeAfterLoad(gson);
        }
    }

    private static JsonElement migrateUnversioned(JsonElement data) {
        if (!data.isJsonObject()) {
            throw new JsonStorageException("Unversioned faction storage must be a JSON object");
        }

        for (Map.Entry<String, JsonElement> entry : data.getAsJsonObject().entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;

            JsonObject faction = entry.getValue().getAsJsonObject();
            addString(faction, "tag", "???");
            addString(faction, "description", TL.GENERIC_DEFAULTDESCRIPTION.toString());
            addString(faction, "defaultRole", Role.RECRUIT.name());
            addBoolean(faction, "open", Conf.newFactionsDefaultOpen);
            addNumber(faction, "maxVaults", Conf.defaultMaxVaults);
            addNumber(faction, "shieldStart", -1);
            addNumber(faction, "shieldEnd", -1);
            addNumber(faction, "pendingShieldStart", -1);
            addNumber(faction, "pendingShieldEnd", -1);
        }

        return data;
    }

    private static void addString(JsonObject object, String name, String value) {
        if (!object.has(name)) object.addProperty(name, value);
    }

    private static void addBoolean(JsonObject object, String name, boolean value) {
        if (!object.has(name)) object.addProperty(name, value);
    }

    private static void addNumber(JsonObject object, String name, Number value) {
        if (!object.has(name)) object.addProperty(name, value);
    }

    private void savePrepared(byte[] prepared, boolean sync) {
        if (writer == null) {
            storage.savePrepared(prepared);
            return;
        }

        writer.write(fileKey, () -> storage.savePrepared(prepared), sync);
    }
}
