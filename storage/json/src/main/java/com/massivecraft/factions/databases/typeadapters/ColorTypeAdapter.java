package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.massivecraft.factions.message.TL;
import org.bukkit.Color;

import java.lang.reflect.Type;
import java.util.logging.Level;

public class ColorTypeAdapter implements JsonDeserializer<Color>, JsonSerializer<Color> {

    private static final String COLOR = "COLOR";

    @Override
    public Color deserialize(JsonElement json, Type typeOfT,
                             JsonDeserializationContext context) throws JsonParseException {
        try {
            JsonObject object = json.getAsJsonObject();

            String[] color = object.get(COLOR).getAsString().split(":");

            return Color.fromRGB(Integer.parseInt(color[0]), Integer.parseInt(color[1]), Integer.parseInt(color[2]));
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to deserialize Color. The invalid value will be ignored.", exception);
            return null;
        }
    }

    @Override
    public JsonElement serialize(Color src, Type typeOfSrc, JsonSerializationContext context) {
        JsonObject object = new JsonObject();

        try {
            object.addProperty(COLOR, src.getRed() + ":" + src.getGreen() + ":" + src.getBlue());
            return object;
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to serialize Color. The partially prepared value will be used.", exception);
            return object;
        }
    }
}
