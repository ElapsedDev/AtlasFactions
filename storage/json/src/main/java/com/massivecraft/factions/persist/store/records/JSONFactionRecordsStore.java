package com.massivecraft.factions.persist.store.records;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionActionRecord;
import com.massivecraft.factions.modules.records.FactionRecords;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.storage.json.OrderedJsonWriter;
import com.massivecraft.factions.storage.json.VersionedJsonFile;

import java.io.File;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class JSONFactionRecordsStore implements FactionRecordsStore {

    private static final Type TYPE = new TypeToken<Map<String, FactionRecords>>(){}.getType();

    private final File file;
    private final OrderedJsonWriter writer;
    private final VersionedJsonFile<Map<String, FactionRecords>> storage;

    public JSONFactionRecordsStore(File file, Gson gson) {
        this(file, gson, null);
    }

    public JSONFactionRecordsStore(File file, Gson gson, OrderedJsonWriter writer) {
        this.file = file;
        this.writer = writer;
        this.storage = new VersionedJsonFile<>(
                file,
                gson,
                TYPE,
                HashMap::new,
                JSONFactionRecordsStore::normalizeAndValidate
        );
    }

    @Override
    public Map<String, FactionRecords> load() {
        return storage.load();
    }

    @Override
    public void save(Map<String, FactionRecords> data, boolean sync) {
        byte[] prepared = storage.prepareSave(data);

        if (writer == null) {
            storage.savePrepared(prepared);
            return;
        }

        writer.write(file.getAbsolutePath(), () -> storage.savePrepared(prepared), sync);
    }

    @Override
    public String name() {
        return file.getName();
    }

    private static void normalizeAndValidate(Map<String, FactionRecords> data) {
        for (Map.Entry<String, FactionRecords> factionEntry : data.entrySet()) {
            String factionId = factionEntry.getKey();
            FactionRecords records = factionEntry.getValue();

            if (factionId == null || factionId.trim().isEmpty() || records == null) {
                throw new JsonStorageException("Faction record storage contains invalid faction data");
            }

            records.normalizeAfterLoad();

            for (Map.Entry<FactionAction, List<FactionActionRecord>> actionEntry
                    : records.getAllActions().entrySet()) {
                validateActions(factionId, actionEntry.getKey(), actionEntry.getValue());
            }
        }
    }

    private static void validateActions(String factionId, FactionAction action,
                                        List<FactionActionRecord> records) {
        if (action == null || records == null) {
            throw new JsonStorageException("Faction record storage contains invalid action data for " + factionId);
        }

        for (FactionActionRecord record : records) {
            if (record == null || record.getAction() != action) {
                throw new JsonStorageException(
                        "Faction record storage contains a mismatched " + action + " record for " + factionId
                );
            }
        }
    }
}
