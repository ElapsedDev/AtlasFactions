package com.massivecraft.factions.platform.bukkit;

import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BukkitPlatformProviderTest {

    @Test
    void alreadyLoadedChunkRemainsLoadedAfterLeaseCompletion() {
        ChunkFixture fixture = new ChunkFixture(true);
        BukkitPlatformProvider.BukkitChunkLoader loader = new BukkitPlatformProvider.BukkitChunkLoader(
                ownedScheduler()
        );

        PlatformRuntime.ChunkLease lease = loader.acquire(fixture.world, 3, 5, false).join();

        assertNotNull(lease);
        lease.close();
        assertTrue(fixture.loaded.get());
        assertEquals(0, fixture.unloads.get());
    }

    @Test
    void newlyLoadedChunkIsReleasedOnlyOnceAfterLeaseCompletion() {
        ChunkFixture fixture = new ChunkFixture(false);
        BukkitPlatformProvider.BukkitChunkLoader loader = new BukkitPlatformProvider.BukkitChunkLoader(
                ownedScheduler()
        );

        PlatformRuntime.ChunkLease lease = loader.acquire(fixture.world, 3, 5, false).join();

        assertNotNull(lease);
        assertTrue(fixture.loaded.get());
        assertEquals(1, fixture.loads.get());

        lease.close();
        lease.close();

        assertFalse(fixture.loaded.get());
        assertEquals(1, fixture.unloads.get());
    }

    private TaskScheduler ownedScheduler() {
        return proxy(TaskScheduler.class, (method, arguments) -> {
            if (method.getName().equals("isOwnedByCurrentThread")) return true;
            throw new UnsupportedOperationException(method.getName());
        });
    }

    @SuppressWarnings("unchecked")
    private <T> T proxy(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, arguments) -> invocation.invoke(method, arguments)
        );
    }

    private final class ChunkFixture {

        private final AtomicBoolean loaded;
        private final AtomicInteger loads;
        private final AtomicInteger unloads;
        private final Chunk chunk;
        private final World world;

        private ChunkFixture(boolean loaded) {
            this.loaded = new AtomicBoolean(loaded);
            this.loads = new AtomicInteger();
            this.unloads = new AtomicInteger();
            this.chunk = proxy(Chunk.class, (method, arguments) -> {
                if (method.getName().equals("isLoaded")) return this.loaded.get();
                if (method.getName().equals("unload")) {
                    this.loaded.set(false);
                    this.unloads.incrementAndGet();
                    return true;
                }
                throw new UnsupportedOperationException(method.getName());
            });
            this.world = proxy(World.class, (method, arguments) -> {
                if (method.getName().equals("isChunkLoaded")) return this.loaded.get();
                if (method.getName().equals("loadChunk")) {
                    this.loaded.set(true);
                    this.loads.incrementAndGet();
                    return true;
                }
                if (method.getName().equals("getChunkAt")) return chunk;
                throw new UnsupportedOperationException(method.getName());
            });
        }
    }

    @FunctionalInterface
    private interface Invocation {

        Object invoke(java.lang.reflect.Method method, Object[] arguments);
    }
}
