package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.EntityType;

import java.lang.reflect.Type;
import java.util.logging.Level;

public class EntityTypeAdapter implements JsonDeserializer<EntityType>, JsonSerializer<EntityType> {

    private static final String ENTITY_TYPE = "entityType";

    @Override
    public EntityType deserialize(JsonElement json, Type typeOfT,
                                  JsonDeserializationContext context) throws JsonParseException {
        try {
            JsonObject object = json.getAsJsonObject();

            String entityType = object.get(ENTITY_TYPE).getAsString();

            return EntityType.valueOf(entityType);
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to deserialize EntityType. The invalid value will be ignored.", exception);
            return null;
        }
    }

    @Override
    public JsonElement serialize(EntityType src, Type typeOfSrc, JsonSerializationContext context) {
        JsonObject object = new JsonObject();

        try {
            object.addProperty(ENTITY_TYPE, src.toString());
            return object;
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to serialize EntityType. The partially prepared value will be used.", exception);
            return object;
        }
    }
}
