package com.massivecraft.factions.integration.combat;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatIntegrationSafetyTest {

    @Test
    void unavailableIntegrationReportsPlayersAsNotTagged() {
        CombatIntegration unavailable = new BukkitCombatHook();

        assertFalse(unavailable.inCombat(null));
        assertEquals("Bukkit", unavailable.getIntegrationName());
    }

    @Test
    void preservesEstablishedCombatHookMethodDescriptors() throws NoSuchMethodException {
        assertSame(void.class, CombatHook.class.getDeclaredMethod("integrate").getReturnType());
        assertSame(
                CombatIntegration.class,
                CombatHook.class.getDeclaredMethod("getInstance").getReturnType()
        );
    }

    @Test
    void runtimeProviderFailureTreatsPlayerAsTaggedAndLogsOnce() {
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

        CombatIntegration safe = new SafeCombatIntegration(new FailingCombatIntegration(), logger);
        Player player = syntheticPlayer();

        assertTrue(safe.inCombat(player));
        assertTrue(safe.inCombat(player));
        assertFalse(safe.inCombat(null));
        assertEquals(1, reports.get());
    }

    private Player syntheticPlayer() {
        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("toString")) return "synthetic-player";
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

    private static final class FailingCombatIntegration implements CombatIntegration {

        @Override
        public String getId() {
            return "failing";
        }

        @Override
        public boolean inCombat(Player player) {
            throw new IllegalStateException("synthetic combat lookup failure");
        }

        @Override
        public String getIntegrationName() {
            return "Failing";
        }
    }
}
