package com.massivecraft.factions.storage.json;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;

public final class JsonTreeCopier {

    private JsonTreeCopier() {}

    public static JsonElement copy(JsonElement source) {
        if (source == null) throw new NullPointerException("source");

        if (source.isJsonArray()) {
            JsonArray copy = new JsonArray();

            for (JsonElement element : source.getAsJsonArray()) {
                copy.add(copy(element));
            }

            return copy;
        }

        if (source.isJsonObject()) {
            JsonObject copy = new JsonObject();

            for (Map.Entry<String, JsonElement> entry : source.getAsJsonObject().entrySet()) {
                copy.add(entry.getKey(), copy(entry.getValue()));
            }

            return copy;
        }

        return source;
    }
}
