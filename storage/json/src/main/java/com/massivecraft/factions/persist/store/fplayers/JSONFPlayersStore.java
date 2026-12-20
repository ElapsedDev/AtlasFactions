package com.massivecraft.factions.persist.store.fplayers;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.storage.json.JsonDataMigration;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.storage.json.OrderedJsonWriter;
import com.massivecraft.factions.storage.json.VersionedJsonFile;
import com.massivecraft.factions.structure.FactionChatMode;
import com.massivecraft.factions.structure.Role;

import java.io.File;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Disk IO store for players.json (load/save only).
 * Owns player JSON validation and schema defaults.
 */
public class JSONFPlayersStore implements FPlayersStore {

    private static final Type TYPE = new TypeToken<Map<String, JSONFPlayer>>() {}.getType();

    private static final String UUID_PATTERN =
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

    private final Gson gson;
    private final String fileKey;
    private final OrderedJsonWriter writer;
    private final VersionedJsonFile<Map<String, JSONFPlayer>> storage;

    public JSONFPlayersStore(File file, Gson gson) {
        this(file, gson, null);
    }

    public JSONFPlayersStore(File file, Gson gson, OrderedJsonWriter writer) {
        Map<Integer, JsonDataMigration> migrations = Collections.singletonMap(
                0,
                JSONFPlayersStore::migrateUnversioned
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
    public FPlayer create(String id) {
        return new JSONFPlayer(id);
    }

    @Override
    public Map<String, FPlayer> load() {
        Map<String, FPlayer> players = new HashMap<>(storage.load());
        // The save validator also runs on detached snapshots. Only clear expired sessions on actual load.
        players.values().forEach(player -> player.setEnteringPassword(false, ""));
        return players;
    }

    @Override
    public void save(Map<String, FPlayer> data, boolean sync) {
        Map<String, JSONFPlayer> out = new HashMap<>();
        for (Map.Entry<String, FPlayer> e : data.entrySet()) {
            out.put(e.getKey(), ((JSONFPlayer) e.getValue()).snapshotForSave(gson));
        }

        savePrepared(storage.prepareSave(out), sync);
    }

    @Override
    public String name() {
        return "players.json";
    }

    private void normalizeAndValidate(Map<String, JSONFPlayer> data) {
        for (Map.Entry<String, JSONFPlayer> entry : data.entrySet()) {
            String id = entry.getKey();
            JSONFPlayer player = entry.getValue();

            if (id == null || !id.matches(UUID_PATTERN)) {
                throw new JsonStorageException("Player storage contains an invalid UUID key: " + id);
            }

            if (player == null) {
                throw new JsonStorageException("Player storage contains null player data for " + id);
            }

            player.setId(id);
            player.normalizeAfterLoad(gson);
        }
    }

    private static JsonElement migrateUnversioned(JsonElement data) {
        if (!data.isJsonObject()) {
            throw new JsonStorageException("Unversioned player storage must be a JSON object");
        }

        for (Map.Entry<String, JsonElement> entry : data.getAsJsonObject().entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;

            JsonObject player = entry.getValue().getAsJsonObject();
            addString(player, "factionId", "0");
            addString(player, "title", "");
            addString(player, "enteringPasswordWarp", "");
            addString(player, "role", Role.NORMAL.name());
            addString(player, "chatMode", FactionChatMode.PUBLIC.name());
            addBoolean(player, "willAutoLeave", true);
            addNumber(player, "power", Conf.powerPlayerStarting);
            addNumber(player, "mapHeight", Conf.mapHeight);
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
