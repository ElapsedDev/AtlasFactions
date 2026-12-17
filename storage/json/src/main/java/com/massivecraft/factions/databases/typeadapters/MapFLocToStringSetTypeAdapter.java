package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.message.TL;

import java.lang.reflect.Type;
import java.util.HashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class MapFLocToStringSetTypeAdapter
        implements JsonDeserializer<Map<FLocation, Set<String>>>,
        JsonSerializer<Map<FLocation, Set<String>>> {

    @Override
    public Map<FLocation, Set<String>> deserialize(JsonElement json, Type typeOfT,
                                                   JsonDeserializationContext context)
            throws JsonParseException {
        try {
            JsonObject object = json.getAsJsonObject();

            if (object == null) return null;

            ConcurrentHashMap<FLocation, Set<String>> locationMap = new ConcurrentHashMap<>();

            Set<String> names;
            String worldName;
            String[] coordinateParts;

            int x, z;

            for (Entry<String, JsonElement> worldEntry : object.entrySet()) {
                worldName = worldEntry.getKey();

                for (Entry<String, JsonElement> locationEntry
                        : worldEntry.getValue().getAsJsonObject().entrySet()) {

                    coordinateParts = locationEntry.getKey().trim().split("[,\\s]+");

                    x = Integer.parseInt(coordinateParts[0]);
                    z = Integer.parseInt(coordinateParts[1]);

                    names = new HashSet<>();
                    for (JsonElement nameElement : locationEntry.getValue().getAsJsonArray()) {
                        names.add(nameElement.getAsString());
                    }

                    if (!names.isEmpty()) locationMap.put(new FLocation(worldName, x, z), names);
                }
            }

            return locationMap;
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to deserialize the FLocation string-set map. The invalid map will be ignored.",
                    exception
            );
            return null;
        }
    }

    @Override
    public JsonElement serialize(Map<FLocation, Set<String>> src, Type typeOfSrc,
                                 JsonSerializationContext context) {
        JsonObject object = new JsonObject();

        try {
            if (src != null) {
                FLocation location;
                String worldName;
                Set<String> names;
                JsonArray nameArray;

                for (Entry<FLocation, Set<String>> entry : src.entrySet()) {
                    location = entry.getKey();
                    worldName = location.getWorldName();
                    names = entry.getValue();

                    if (names == null || names.isEmpty()) {
                        continue;
                    }

                    nameArray = new JsonArray();
                    for (String name : names) {
                        nameArray.add(new JsonPrimitive(name));
                    }

                    if (!object.has(worldName)) {
                        object.add(worldName, new JsonObject());
                    }

                    object.get(worldName)
                            .getAsJsonObject()
                            .add(location.getCoordString(), nameArray);
                }
            }
            return object;
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to serialize the FLocation string-set map. The partially prepared map will be used.",
                    exception
            );
            return object;
        }
    }
}
