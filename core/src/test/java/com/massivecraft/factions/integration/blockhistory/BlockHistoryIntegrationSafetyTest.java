package com.massivecraft.factions.integration.blockhistory;

import org.bukkit.block.Block;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockHistoryIntegrationSafetyTest {

    @Test
    void unavailableIntegrationReturnsNoHistory() {
        BlockHistoryIntegration unavailable = new UnavailableBlockHistoryIntegration();

        assertTrue(unavailable.lookup(null, 0).isEmpty());
        assertEquals("Unavailable", unavailable.getIntegrationName());
    }

    @Test
    void hookReturnsTheNeutralContract() throws Exception {
        assertSame(
                BlockHistoryIntegration.class,
                BlockHistoryHook.class.getDeclaredMethod("getInstance").getReturnType()
        );
    }

    @Test
    void runtimeProviderFailuresReturnNoHistoryAndLogOnce() {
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

        BlockHistoryIntegration safe = new SafeBlockHistoryIntegration(
                new FailingBlockHistoryIntegration(),
                logger
        );
        Block block = syntheticBlock();

        assertTrue(safe.lookup(block, 0).isEmpty());
        assertTrue(safe.lookup(block, 0).isEmpty());
        assertTrue(safe.lookup(null, 0).isEmpty());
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

    private static final class FailingBlockHistoryIntegration implements BlockHistoryIntegration {

        @Override
        public List<BlockHistoryEntry> lookup(Block block, int time) {
            throw new IllegalStateException("synthetic lookup failure");
        }

        @Override
        public String getIntegrationName() {
            return "Failing";
        }
    }
}
