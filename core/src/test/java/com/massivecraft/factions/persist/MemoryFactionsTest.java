package com.massivecraft.factions.persist;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.persist.store.factions.FactionsStore;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemoryFactionsTest {

    private TestFactionsStore store;
    private MemoryFactions factions;
    private Faction atlas;
    private Faction atlasGuard;

    @BeforeEach
    void setUp() {
        store = new TestFactionsStore();
        atlas = store.add("10", "Atlas");
        atlasGuard = store.add("14", "AtlasGuard");
        factions = new MemoryFactions(store);
    }

    @Test
    void loadIndexesFactionsAndCreatesRequiredSystemFactions() {
        assertSame(atlas, factions.getFactionById("10"));
        assertSame(factions.getWilderness(), factions.getFactionById("missing"));
        assertSame(factions.getWilderness(), factions.getNone());
        assertTrue(factions.isValidFactionId("0"));
        assertTrue(factions.isValidFactionId("-1"));
        assertTrue(factions.isValidFactionId("-2"));
        assertFalse(factions.isValidFactionId("missing"));
    }

    @Test
    void tagLookupsAreCaseInsensitiveAndSupportPrefixes() {
        assertSame(atlas, factions.getByTag("aTlAs"));
        assertSame(atlasGuard, factions.getBestTagMatch("atlasg"));
        assertTrue(factions.isTagTaken("ATLAS"));
        assertNull(factions.getByTag("unknown"));
    }

    @Test
    void tagLookupNormalizesColorAndPunctuation() {
        atlas.setTag(ChatColor.RED + "Atlas-Core");

        assertSame(atlas, factions.getByTag("atlascore"));
    }

    @Test
    void tagIndexRepairsItselfAfterAnExternalRename() {
        assertSame(atlas, factions.getByTag("Atlas"));

        atlas.setTag("Citadel");

        assertNull(factions.getByTag("Atlas"));
        assertSame(atlas, factions.getByTag("citadel"));
        assertTrue(factions.isTagTaken("CITADEL"));
    }

    @Test
    void createFactionContinuesAfterHighestNumericId() {
        Faction created = factions.createFaction();

        assertEquals("15", created.getId());
        assertSame(created, factions.getFactionById("15"));
    }

    @Test
    void saveUsesSnapshotContainingNormalAndSystemFactions() {
        factions.save(true);

        assertEquals(5, store.saved.size());
        assertTrue(store.saved.containsKey("10"));
        assertTrue(store.saved.containsKey("14"));
        assertTrue(store.saved.containsKey("0"));
        assertTrue(store.saved.containsKey("-1"));
        assertTrue(store.saved.containsKey("-2"));
    }

    private static final class TestFactionsStore implements FactionsStore {

        private final Map<String, Faction> loaded = new HashMap<>();
        private Map<String, Faction> saved = Collections.emptyMap();

        Faction add(String id, String tag) {
            Faction faction = create(id);
            faction.setTag(tag);
            loaded.put(id, faction);
            return faction;
        }

        @Override
        public Map<String, Faction> load() {
            return new HashMap<>(loaded);
        }

        @Override
        public void save(Map<String, Faction> data, boolean sync) {
            saved = new HashMap<>(data);
        }

        @Override
        public String name() {
            return "test-factions";
        }

        @Override
        public Faction create(String id) {
            Map<String, Object> values = new HashMap<>();
            values.put("id", id);
            values.put("tag", "???");
            values.put("description", "");

            return (Faction) Proxy.newProxyInstance(
                    Faction.class.getClassLoader(),
                    new Class<?>[]{Faction.class},
                    (proxy, method, arguments) -> {
                        String methodName = method.getName();

                        if (methodName.equals("getId")) return values.get("id");
                        if (methodName.equals("setId")) return set(values, "id", arguments[0]);
                        if (methodName.equals("getTag")) return values.get("tag");
                        if (methodName.equals("setTag")) return set(values, "tag", arguments[0]);
                        if (methodName.equals("getDescription")) return values.get("description");
                        if (methodName.equals("setDescription")) {
                            return set(values, "description", arguments[0]);
                        }
                        if (methodName.equals("hashCode")) return System.identityHashCode(proxy);
                        if (methodName.equals("equals")) return proxy == arguments[0];
                        if (methodName.equals("toString")) return "TestFaction[" + values.get("id") + "]";
                        return primitiveDefault(method.getReturnType());
                    }
            );
        }

        private static Object set(Map<String, Object> values, String key, Object value) {
            values.put(key, value);
            return null;
        }

        private static Object primitiveDefault(Class<?> type) {
            if (!type.isPrimitive() || type == Void.TYPE) return null;
            if (type == Boolean.TYPE) return false;
            if (type == Character.TYPE) return '\0';
            if (type == Byte.TYPE) return (byte) 0;
            if (type == Short.TYPE) return (short) 0;
            if (type == Integer.TYPE) return 0;
            if (type == Long.TYPE) return 0L;
            if (type == Float.TYPE) return 0.0F;
            return 0.0D;
        }
    }
}
