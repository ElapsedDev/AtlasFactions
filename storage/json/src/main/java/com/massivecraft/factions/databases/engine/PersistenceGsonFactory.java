package com.massivecraft.factions.databases.engine;

import com.google.gson.GsonBuilder;
import com.google.gson.InstanceCreator;
import com.google.gson.reflect.TypeToken;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.databases.typeadapters.ColorTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.EntityTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.EnumTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.FactionActionTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.FLocationTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.InventoryTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.ItemstackTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.LocationTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.MapFLocToStringSetTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.MissionTypeAdapter;
import com.massivecraft.factions.databases.typeadapters.PermissionsMapTypeAdapter;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.Permissable;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionActionRecord;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PersistenceGsonFactory {

    private PersistenceGsonFactory() {
    }

    public static GsonBuilder createBuilder(String factionChestTitle) {
        Type mapFLocToStringSetType = new TypeToken<Map<FLocation, Set<String>>>() {}.getType();
        Type accessTypeAdapter = new TypeToken<Map<Permissable, Map<PermissableAction, Access>>>() {}.getType();
        Type factionActionsType = new TypeToken<EnumMap<FactionAction, List<FactionActionRecord>>>() {}.getType();

        return new GsonBuilder()
                .setPrettyPrinting()
                .disableHtmlEscaping()
                .serializeNulls()
                .enableComplexMapKeySerialization()
                .excludeFieldsWithModifiers(Modifier.TRANSIENT, Modifier.VOLATILE)
                .registerTypeAdapter(accessTypeAdapter, new PermissionsMapTypeAdapter())
                .registerTypeAdapter(mapFLocToStringSetType, new MapFLocToStringSetTypeAdapter())
                .registerTypeAdapter(factionActionsType,
                        (InstanceCreator<EnumMap<FactionAction, List<FactionActionRecord>>>) type ->
                                new EnumMap<>(FactionAction.class))
                .registerTypeAdapter(FactionActionRecord.class, new FactionActionTypeAdapter())
                .registerTypeAdapter(FLocation.class, new FLocationTypeAdapter())
                .registerTypeAdapter(EntityType.class, new EntityTypeAdapter())
                .registerTypeAdapter(Inventory.class, new InventoryTypeAdapter(factionChestTitle))
                .registerTypeAdapter(Location.class, new LocationTypeAdapter())
                .registerTypeAdapter(ItemStack.class, new ItemstackTypeAdapter())
                .registerTypeAdapter(Color.class, new ColorTypeAdapter())
                .registerTypeAdapter(MissionType.class, new MissionTypeAdapter())
                .registerTypeAdapterFactory(EnumTypeAdapter.ENUM_FACTORY)
                .serializeSpecialFloatingPointValues();
    }
}
