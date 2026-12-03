package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.util.MaterialResolver;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Type;
import java.util.logging.Level;

public class ItemstackTypeAdapter implements JsonDeserializer<ItemStack>, JsonSerializer<ItemStack> {

    private static final String MATERIAL = "material";
    private static final String DATA = "data";

    @Override
    public ItemStack deserialize(JsonElement json, Type typeOfT,
                                 JsonDeserializationContext context) throws JsonParseException {
        try {
            JsonObject object = json.getAsJsonObject();

            String material = object.get(MATERIAL).getAsString();
            int data = object.get(DATA).getAsInt();

            return MaterialResolver.createItem(material, 1, data);
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to deserialize ItemStack. The invalid value will be ignored.", exception);
            return null;
        }
    }

    @Override
    public JsonElement serialize(ItemStack src, Type typeOfSrc, JsonSerializationContext context) {
        JsonObject object = new JsonObject();

        try {
            object.addProperty(MATERIAL, src.getType().name());
            object.addProperty(DATA, src.getDurability());

            return object;
        } catch (Exception exception) {
            TL.print(Level.WARNING,
                    "Unable to serialize ItemStack. The partially prepared value will be used.", exception);
            return object;
        }
    }
}
