package com.massivecraft.factions.util;

import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MaterialResolverTest {

    @AfterEach
    void resetCompatibility() {
        Compatibility.reset();
    }

    @Test
    void materialDataSuffixIsOptional() {
        AtomicReference<String> material = new AtomicReference<>();
        AtomicInteger data = new AtomicInteger();

        Compatibility.install(proxy((method, arguments) -> {
            if (!method.getName().equals("createItem")) return null;

            material.set((String) arguments[0]);
            data.set((int) arguments[2]);
            return null;
        }));

        MaterialResolver.createItem("STONE", 1);
        assertEquals("STONE", material.get());
        assertEquals(0, data.get());

        MaterialResolver.createItem("STAINED_GLASS:5", 1);
        assertEquals("STAINED_GLASS", material.get());
        assertEquals(5, data.get());

        MaterialResolver.createItem("minecraft:stone", 1);
        assertEquals("minecraft:stone", material.get());
        assertEquals(0, data.get());
    }

    private CompatibilityAdapter proxy(Invocation invocation) {
        return (CompatibilityAdapter) Proxy.newProxyInstance(
                CompatibilityAdapter.class.getClassLoader(),
                new Class<?>[]{CompatibilityAdapter.class},
                (proxy, method, arguments) -> invocation.invoke(method, arguments)
        );
    }

    @FunctionalInterface
    private interface Invocation {

        Object invoke(java.lang.reflect.Method method, Object[] arguments);
    }
}
