package com.massivecraft.factions.persist;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.persist.store.fplayers.FPlayersStore;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemoryFPlayersTest {

    private static final UUID EXISTING_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID NEW_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private TestFPlayersStore store;
    private MemoryFPlayers fPlayers;
    private FPlayer existing;

    @BeforeEach
    void setUp() {
        store = new TestFPlayersStore();
        existing = store.add(EXISTING_ID.toString());
        fPlayers = new MemoryFPlayers(store);
    }

    @Test
    void idAndPlayerLookupsReturnTheSameCachedInstance() {
        Player player = player(Player.class, EXISTING_ID);
        OfflinePlayer offlinePlayer = player(OfflinePlayer.class, EXISTING_ID);

        assertSame(existing, fPlayers.getById(EXISTING_ID.toString()));
        assertSame(existing, fPlayers.getByPlayer(player));
        assertSame(existing, fPlayers.getByOfflinePlayer(offlinePlayer));
        assertNull(fPlayers.getByPlayer(null));
        assertNull(fPlayers.getByOfflinePlayer(null));
        assertNull(fPlayers.getById(null));
    }

    @Test
    void unknownIdIsCreatedOnceAndThenCached() {
        FPlayer first = fPlayers.getById(NEW_ID.toString());
        FPlayer second = fPlayers.getById(NEW_ID.toString());

        assertSame(first, second);
        assertEquals(1, store.createCountFor(NEW_ID.toString()));
        assertEquals(2, fPlayers.getAllFPlayers().size());
    }

    @Test
    void concurrentLookupCreatesOneCachedPlayer() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<FPlayer>> lookups = new ArrayList<>();

        try {
            for (int index = 0; index < 16; index++) {
                lookups.add(executor.submit(() -> {
                    start.await();
                    return fPlayers.getById(NEW_ID.toString());
                }));
            }

            start.countDown();
            FPlayer expected = lookups.get(0).get();

            for (Future<FPlayer> lookup : lookups) {
                assertSame(expected, lookup.get());
            }

            assertEquals(1, store.createCountFor(NEW_ID.toString()));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void exposedPlayerCollectionCannotMutateTheManager() {
        assertThrows(UnsupportedOperationException.class, () -> fPlayers.getAllFPlayers().clear());
        assertEquals(1, fPlayers.getAllFPlayers().size());
    }

    @Test
    void removeAndSaveOperateOnTheCurrentInMemorySnapshot() {
        fPlayers.getById(NEW_ID.toString());
        fPlayers.remove(EXISTING_ID.toString());
        fPlayers.save(true);

        assertEquals(Collections.singleton(NEW_ID.toString()), store.saved.keySet());
    }

    private static <T> T player(Class<T> type, UUID id) {
        Object proxy = Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (instance, method, arguments) -> {
                    if (method.getName().equals("getUniqueId")) return id;
                    if (method.getName().equals("toString")) return type.getSimpleName() + "[" + id + "]";
                    if (method.getName().equals("hashCode")) return id.hashCode();
                    if (method.getName().equals("equals")) return instance == arguments[0];
                    return null;
                }
        );
        return type.cast(proxy);
    }

    private static final class TestFPlayersStore implements FPlayersStore {

        private final Map<String, FPlayer> loaded = new HashMap<>();
        private final Map<String, Integer> creates = new HashMap<>();
        private Map<String, FPlayer> saved = Collections.emptyMap();

        FPlayer add(String id) {
            FPlayer fPlayer = fPlayer(id);
            loaded.put(id, fPlayer);
            return fPlayer;
        }

        int createCountFor(String id) {
            Integer count = creates.get(id);
            return count == null ? 0 : count;
        }

        @Override
        public Map<String, FPlayer> load() {
            return new HashMap<>(loaded);
        }

        @Override
        public void save(Map<String, FPlayer> data, boolean sync) {
            saved = new HashMap<>(data);
        }

        @Override
        public String name() {
            return "test-fplayers";
        }

        @Override
        public FPlayer create(String id) {
            creates.put(id, createCountFor(id) + 1);
            return fPlayer(id);
        }

        private FPlayer fPlayer(String id) {
            return (FPlayer) Proxy.newProxyInstance(
                    FPlayer.class.getClassLoader(),
                    new Class<?>[]{FPlayer.class},
                    (proxy, method, arguments) -> {
                        if (method.getName().equals("getId")) return id;
                        if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                        if (method.getName().equals("equals")) return proxy == arguments[0];
                        if (method.getName().equals("toString")) return "TestFPlayer[" + id + "]";
                        return primitiveDefault(method.getReturnType());
                    }
            );
        }

        private Object primitiveDefault(Class<?> type) {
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
