package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.message.TL;

import java.lang.reflect.Type;
import java.util.logging.Level;

public class MissionTypeAdapter implements JsonDeserializer<MissionType>, JsonSerializer<MissionType> {

    private static final String MISSION = "MISSION";

    @Override
    public MissionType deserialize(JsonElement json, Type typeOfT,
                                   JsonDeserializationContext context) throws JsonParseException {
        try {
            JsonObject object = json.getAsJsonObject();

            String mission = object.get(MISSION).getAsString();

            return MissionType.valueOf(mission);
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to deserialize MissionType. The invalid value will be ignored.", exception);
            return null;
        }
    }

    @Override
    public JsonElement serialize(MissionType src, Type typeOfSrc, JsonSerializationContext context) {

        JsonObject object = new JsonObject();

        try {
            object.addProperty(MISSION, src.name());
            return object;
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to serialize MissionType. The partially prepared value will be used.", exception);
            return object;
        }
    }
}
