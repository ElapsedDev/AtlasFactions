package com.massivecraft.factions.persist.store.misc;

import com.google.gson.Gson;
import com.massivecraft.factions.storage.json.JsonStorageException;
import com.massivecraft.factions.storage.json.OrderedJsonWriter;
import com.massivecraft.factions.storage.json.VersionedJsonFile;
import com.massivecraft.factions.structure.FactionTagReserve;

import java.io.File;
import java.util.Map;
import java.util.UUID;

public final class JSONMiscDataStore implements MiscDataStore {

    private final File file;
    private final OrderedJsonWriter writer;
    private final VersionedJsonFile<MiscDataState> storage;

    public JSONMiscDataStore(File file, Gson gson) {
        this(file, gson, null);
    }

    public JSONMiscDataStore(File file, Gson gson, OrderedJsonWriter writer) {
        this.file = file;
        this.writer = writer;
        this.storage = new VersionedJsonFile<>(
                file,
                gson,
                MiscDataState.class,
                MiscDataState::new,
                JSONMiscDataStore::normalizeAndValidate
        );
    }

    @Override
    public MiscDataState load() {
        return storage.load();
    }

    @Override
    public void save(MiscDataState data, boolean sync) {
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

    private static void normalizeAndValidate(MiscDataState data) {
        data.normalizeAfterLoad();

        for (Map.Entry<UUID, Map<String, Long>> playerHomes : data.homes.entrySet()) {
            if (playerHomes.getKey() == null || playerHomes.getValue() == null) {
                throw new JsonStorageException("Misc storage contains invalid player home data");
            }

            for (Map.Entry<String, Long> home : playerHomes.getValue().entrySet()) {
                if (home.getKey() == null || home.getKey().trim().isEmpty() || home.getValue() == null) {
                    throw new JsonStorageException(
                            "Misc storage contains invalid home data for " + playerHomes.getKey()
                    );
                }
            }
        }

        for (FactionTagReserve reservedTag : data.reservedTags) {
            if (reservedTag == null
                    || reservedTag.getPlayer() == null
                    || reservedTag.getFaction() == null
                    || reservedTag.getFaction().trim().isEmpty()) {
                throw new JsonStorageException("Misc storage contains invalid reserved tag data");
            }
        }
    }
}
