package com.massivecraft.factions.storage.json;

import com.massivecraft.factions.databases.engine.Persist;
import com.massivecraft.factions.persist.store.backend.StorageProvider;
import com.massivecraft.factions.persist.store.backend.StorageRuntime;

import java.io.File;
import java.util.logging.Logger;

public final class JsonStorageProvider implements StorageProvider {

    @Override
    public String getName() {
        return "JSON";
    }

    @Override
    public StorageRuntime open(File dataDirectory, Logger logger, String factionChestTitle) {
        return new Persist(dataDirectory, logger, factionChestTitle);
    }
}
