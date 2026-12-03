package com.massivecraft.factions.persist.store.backend;


import java.io.File;
import java.util.logging.Logger;

public interface StorageProvider {

    String getName();

    StorageRuntime open(File dataDirectory, Logger logger, String factionChestTitle);
}
