package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.message.TL;

import java.lang.reflect.Type;
import java.util.logging.Level;

public class FLocationTypeAdapter implements JsonDeserializer<FLocation>, JsonSerializer<FLocation> {

    private static final String WORLD = "world";
    private static final String X = "x";
    private static final String Z = "z";
    private static final String TIMESTAMP = "timestamp";

    @Override
    public FLocation deserialize(JsonElement json, Type typeOfT,
                                 JsonDeserializationContext context) throws JsonParseException {
        try {
            JsonObject object = json.getAsJsonObject();

            String worldName = object.get(WORLD).getAsString();
            int x = object.get(X).getAsInt();
            int z = object.get(Z).getAsInt();

            if (object.has(TIMESTAMP)) {
                long timestamp = object.get(TIMESTAMP).getAsLong();
                return new FLocation(worldName, x, z, timestamp);
            }

            return new FLocation(worldName, x, z);
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to deserialize FLocation. The invalid value will be ignored.", exception);
            return null;
        }
    }

    @Override
    public JsonElement serialize(FLocation src, Type typeOfSrc, JsonSerializationContext context) {
        JsonObject object = new JsonObject();

        try {
            object.addProperty(WORLD, src.getWorldName());
            object.addProperty(X, src.getX());
            object.addProperty(Z, src.getZ());
            object.addProperty(TIMESTAMP, src.getTimestamp());

            return object;
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to serialize FLocation. The partially prepared value will be used.", exception);
            return object;
        }
    }
}
