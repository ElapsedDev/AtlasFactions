package com.massivecraft.factions.storage.json;

import com.google.gson.JsonElement;

@FunctionalInterface
public interface JsonDataMigration {

    JsonElement migrate(JsonElement data);

}
