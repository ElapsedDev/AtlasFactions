package com.massivecraft.factions.tasks;

import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FactionValueCheckTest {

    @Test
    void negativeWorldHeightUsesSnapshotSectionIndexes() {
        List<Integer> visitedSections = new ArrayList<>();
        ChunkSnapshot snapshot = proxy(ChunkSnapshot.class, (method, arguments) -> {
            if (!method.getName().equals("isSectionEmpty")) return null;

            int sectionIndex = (int) arguments[0];
            visitedSections.add(sectionIndex);
            return sectionIndex != 0;
        });
        CompatibilityAdapter compatibility = proxy(CompatibilityAdapter.class, (method, arguments) -> {
            if (!method.getName().equals("getBlockType")) return null;

            int x = (int) arguments[1];
            int y = (int) arguments[2];
            int z = (int) arguments[3];
            return x == 0 && y == -64 && z == 0 ? Material.STONE : Material.AIR;
        });

        Map<String, Integer> counts = FactionValueCheck.countValuedBlocks(
                compatibility,
                snapshot,
                -64,
                320,
                Collections.singleton(Material.STONE)
        );

        assertEquals(Integer.valueOf(1), counts.get(Material.STONE.name()));
        assertEquals(24, visitedSections.size());

        for (int index = 0; index < visitedSections.size(); index++) {
            assertEquals(Integer.valueOf(index), visitedSections.get(index));
        }
    }

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, arguments) -> invocation.invoke(method, arguments)
        );
    }

    @FunctionalInterface
    private interface Invocation {

        Object invoke(java.lang.reflect.Method method, Object[] arguments);
    }
}
