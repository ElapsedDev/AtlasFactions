package com.massivecraft.factions.structure;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.objects.BlockCoordinates;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FactionValueStateTest {

    @Test
    void collectionGettersReturnDetachedState() {
        FactionValue value = new FactionValue(faction("12", "Atlas"));
        BlockCoordinates coordinates = new BlockCoordinates(1, 64, 2, "world");

        value.mergeBlockValue("DIAMOND_BLOCK", 4);
        value.mergeItemValue("diamond", 3);
        value.putSpawnerValue(coordinates, new FactionSpawnerValue(EntityType.ZOMBIE, 2));

        Map<String, Integer> blocks = value.getBlockValue();
        Map<String, Integer> items = value.getItemValue();
        Map<BlockCoordinates, FactionSpawnerValue> spawners = value.getSpawnerValues();

        blocks.clear();
        items.clear();
        spawners.get(coordinates).setAmount(20);
        spawners.clear();

        assertEquals(4, value.getBlockValue().get("DIAMOND_BLOCK"));
        assertEquals(3, value.getItemValue().get("diamond"));
        assertEquals(2, value.getSpawnerValue(coordinates).getAmount());
    }

    private Faction faction(String id, String tag) {
        return (Faction) Proxy.newProxyInstance(
                Faction.class.getClassLoader(),
                new Class<?>[]{Faction.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("getId")) return id;
                    if (method.getName().equals("getTag")) return tag;
                    throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
