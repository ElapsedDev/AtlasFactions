package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.Location;

import java.lang.reflect.Type;
import java.util.logging.Level;

public class LocationTypeAdapter implements JsonSerializer<Location>, JsonDeserializer<Location> {

    private static final String WORLD = "world";
    private static final String X = "x";
    private static final String Y = "y";
    private static final String Z = "z";

    @Override
    public JsonElement serialize(Location location, Type type,
                                 JsonSerializationContext context) {
        JsonObject object = new JsonObject();
        try {
            object.add(X, new JsonPrimitive(location.getX()));
            object.add(Y, new JsonPrimitive(location.getY()));
            object.add(Z, new JsonPrimitive(location.getZ()));
            object.add(WORLD, new JsonPrimitive(location.getWorld().getName()));
            return object;
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to serialize Location. The partially prepared value will be used.", exception);
            return object;
        }
    }

    @Override
    public Location deserialize(JsonElement jsonElement, Type type,
                                JsonDeserializationContext context) {
        JsonObject object = jsonElement.getAsJsonObject();
        try {
            return new Location(
                    Bukkit.getWorld(object.get(WORLD).getAsString()),
                    object.get(X).getAsDouble(),
                    object.get(Y).getAsDouble(),
                    object.get(Z).getAsDouble()
            );
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to deserialize Location. The invalid value will be ignored.", exception);
            return null;
        }
    }
}
