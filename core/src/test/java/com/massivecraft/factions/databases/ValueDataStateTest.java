package com.massivecraft.factions.databases;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.structure.FactionValue;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ValueDataStateTest {

    @Test
    void snapshotCannotModifyTheOwnedValueIndex() {
        String factionId = UUID.randomUUID().toString();
        FactionValue value = new FactionValue(faction(factionId));

        try {
            ValueData.put(factionId, value);

            Map<String, FactionValue> snapshot = ValueData.snapshot();
            snapshot.clear();

            assertSame(value, ValueData.get(factionId));
            assertEquals(factionId, ValueData.get(factionId).getId());
        } finally {
            ValueData.remove(factionId);
        }
    }

    private Faction faction(String id) {
        return (Faction) Proxy.newProxyInstance(
                Faction.class.getClassLoader(),
                new Class<?>[]{Faction.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("getId")) return id;
                    if (method.getName().equals("getTag")) return "Atlas";
                    throw new UnsupportedOperationException(method.getName());
                }
        );
    }
}
