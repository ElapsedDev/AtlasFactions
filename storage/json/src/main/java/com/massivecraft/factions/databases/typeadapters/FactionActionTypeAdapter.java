package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionActionRecord;

import java.lang.reflect.Type;

public final class FactionActionTypeAdapter
        implements JsonSerializer<FactionActionRecord>, JsonDeserializer<FactionActionRecord> {

    private static final String ACTION = "action";
    private static final String PAYLOAD = "payload";

    @Override
    public JsonElement serialize(FactionActionRecord src, Type typeOfSrc,
                                 JsonSerializationContext context) {
        JsonObject object = new JsonObject();
        object.addProperty(ACTION, src.getAction().name());
        object.add(PAYLOAD, context.serialize(src, src.getClass()));
        return object;
    }

    @Override
    public FactionActionRecord deserialize(JsonElement json, Type typeOfT,
                                           JsonDeserializationContext context)
            throws JsonParseException {

        if (!json.isJsonObject()) throw new JsonParseException("FactionActionRecord must be an object");
        JsonObject object = json.getAsJsonObject();

        JsonElement actionElement = object.get(ACTION);
        if (actionElement == null) throw new JsonParseException("Missing 'action'");

        FactionAction action;
        try {
            action = FactionAction.valueOf(actionElement.getAsString());
        } catch (IllegalArgumentException exception) {
            // unknown action (file from newer version). skip or handle gracefully
            throw new JsonParseException("Unknown action: " + actionElement.getAsString(), exception);
        }

        JsonElement payloadElement = object.get(PAYLOAD);
        if (payloadElement == null) throw new JsonParseException("Missing 'payload'");

        Class<? extends FactionActionRecord> clazz = action.getRecordClass();
        if (clazz == null) throw new JsonParseException("No recordClass mapped for action: " + action);

        return context.deserialize(payloadElement, clazz);
    }
}
