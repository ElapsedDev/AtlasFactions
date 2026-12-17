package com.massivecraft.factions.integration.spawners;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpawnerIntegrationSafetyTest {

    @Test
    void bukkitFallbackAlwaysUsesOne() {
        SpawnerIntegration fallback = new BukkitSpawnerHook();

        assertEquals(1, fallback.getSpawnerStackCount((Location) null));
        assertEquals(1, fallback.getSpawnerStackCount((Block) null));
        assertEquals("bukkit", fallback.getId());
        assertEquals("Bukkit", fallback.getIntegrationName());
    }

    @Test
    void preservesEstablishedHookDescriptors() throws Exception {
        assertSame(void.class, SpawnerHook.class.getDeclaredMethod("integrate").getReturnType());
        assertSame(
                SpawnerIntegration.class,
                SpawnerHook.class.getDeclaredMethod("getInstance").getReturnType()
        );
    }

    @Test
    void scansRejectUnknownCountsAndPreserveValidSingleAndStackedCounts() {
        Location location = new Location(null, 1, 64, 1);
        Logger logger = Logger.getAnonymousLogger();
        SpawnerIntegration invalid = new SafeSpawnerIntegration(new ZeroSpawnerIntegration(), logger);
        SpawnerIntegration broken = new SafeSpawnerIntegration(new BukkitSpawnerHook() {
            @Override
            public int getSpawnerStackCount(Location at) {
                throw new NoSuchMethodError("incompatible provider");
            }
        }, logger);
        SpawnerIntegration stacked = new SafeSpawnerIntegration(new BukkitSpawnerHook() {
            @Override
            public int getSpawnerStackCount(Location at) {
                return 10;
            }
        }, logger);

        assertEquals(1, new BukkitSpawnerHook().readStackCountForScan(location));
        assertEquals(10, stacked.readStackCountForScan(location));
        assertThrows(IllegalStateException.class, () -> invalid.readStackCountForScan(location));
        assertThrows(IllegalStateException.class, () -> broken.readStackCountForScan(location));
    }

    @Test
    void invalidCountsAndRuntimeFailuresUseOneAndLogOnce() {
        AtomicInteger reports = new AtomicInteger();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                reports.incrementAndGet();
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });

        Location location = new Location(null, 1, 64, 1);
        Block block = syntheticBlock();
        SpawnerIntegration invalid = new SafeSpawnerIntegration(new ZeroSpawnerIntegration(), logger);
        SpawnerIntegration failing = new SafeSpawnerIntegration(new FailingSpawnerIntegration(), logger);

        assertEquals(1, invalid.getSpawnerStackCount(location));
        assertEquals(1, invalid.getSpawnerStackCount(block));
        assertEquals(1, failing.getSpawnerStackCount(location));
        assertEquals(1, failing.getSpawnerStackCount(block));
        assertEquals(1, reports.get());
    }

    private Block syntheticBlock() {
        return (Block) Proxy.newProxyInstance(
                Block.class.getClassLoader(),
                new Class<?>[]{Block.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("toString")) return "synthetic-block";
                    if (method.getReturnType() == boolean.class) return false;
                    if (method.getReturnType() == byte.class) return (byte) 0;
                    if (method.getReturnType() == short.class) return (short) 0;
                    if (method.getReturnType() == int.class) return 0;
                    if (method.getReturnType() == long.class) return 0L;
                    if (method.getReturnType() == float.class) return 0F;
                    if (method.getReturnType() == double.class) return 0D;
                    if (method.getReturnType() == char.class) return '\0';
                    return null;
                }
        );
    }

    private static final class ZeroSpawnerIntegration implements SpawnerIntegration {

        @Override
        public int getSpawnerStackCount(Location location) {
            return 0;
        }

        @Override
        public int getSpawnerStackCount(Block block) {
            return -10;
        }

        @Override
        public String getIntegrationName() {
            return "Zero";
        }
    }

    private static final class FailingSpawnerIntegration implements SpawnerIntegration {

        @Override
        public int getSpawnerStackCount(Location location) {
            throw new IllegalStateException("synthetic location failure");
        }

        @Override
        public int getSpawnerStackCount(Block block) {
            throw new IllegalStateException("synthetic block failure");
        }

        @Override
        public String getIntegrationName() {
            return "Failing";
        }
    }
}
