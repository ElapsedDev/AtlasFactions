package com.massivecraft.factions.databases.typeadapters;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.massivecraft.factions.util.InventoryUtil;
import org.bukkit.inventory.Inventory;

import java.lang.reflect.Type;

public class InventoryTypeAdapter implements JsonSerializer<Inventory>, JsonDeserializer<Inventory> {

    private static final String CONTENTS = "contents";

    private final String factionChestTitle;

    public InventoryTypeAdapter(String factionChestTitle) {
        this.factionChestTitle = factionChestTitle;
    }

    @Override
    public JsonElement serialize(Inventory inventory, Type type,
                                 JsonSerializationContext context) {

        JsonObject object = new JsonObject();
        object.add(CONTENTS, new JsonPrimitive(InventoryUtil.toBase64(inventory)));
        return object;
    }

    @Override
    public Inventory deserialize(JsonElement jsonElement, Type type,
                                 JsonDeserializationContext context) {
        JsonObject object = jsonElement.getAsJsonObject();
        return InventoryUtil.fromBase64(object.get(CONTENTS).getAsString(), factionChestTitle);
    }
}
