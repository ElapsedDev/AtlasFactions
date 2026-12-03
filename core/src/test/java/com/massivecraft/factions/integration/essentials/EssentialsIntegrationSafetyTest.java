package com.massivecraft.factions.integration.essentials;

import org.bukkit.Location;
import org.bukkit.World;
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

class EssentialsIntegrationSafetyTest {

    @Test
    void bukkitFallbackIsNonNullAndDeclinesOptionalBehavior() {
        EssentialsIntegration fallback = new BukkitEssentials();

        assertFalse(fallback.canFly(null));
        assertFalse(fallback.handleTeleport(null, null));
        assertFalse(fallback.isVanished(null));
        assertTrue(fallback.getOnlineHomes().isEmpty());
        assertFalse(fallback.deleteHome(null, null));
        assertEquals("BukkitEssentials", fallback.getIntegrationName());
    }

    @Test
    void preservesEstablishedHookDescriptors() throws Exception {
        assertSame(void.class, EssentialsHook.class.getDeclaredMethod("integrate").getReturnType());
        assertSame(
                EssentialsIntegration.class,
                EssentialsHook.class.getDeclaredMethod("getInstance").getReturnType()
        );
    }

    @Test
    void backCommandMatchingDoesNotCaptureOtherCommands() {
        assertTrue(BukkitEssentialsIntegration.isBackCommand("/back"));
        assertTrue(BukkitEssentialsIntegration.isBackCommand(" /BACK home "));
        assertFalse(BukkitEssentialsIntegration.isBackCommand("/backpack"));
        assertFalse(BukkitEssentialsIntegration.isBackCommand("/eback"));
        assertFalse(BukkitEssentialsIntegration.isBackCommand(null));
    }

    @Test
    void runtimeFailuresUseSafeOperationSpecificResultsAndLogOnce() {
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

        EssentialsIntegration safe = new SafeEssentialsIntegration(
                new FailingEssentialsIntegration(),
                logger
        );
        Player player = synthetic(Player.class);
        World world = synthetic(World.class);
        Location location = new Location(world, 1, 64, 1);

        assertFalse(safe.handleTeleport(player, location));
        assertFalse(safe.handleTeleport(player, location));
        assertTrue(safe.isVanished(player));
        assertTrue(safe.isVanished(player));
        assertTrue(safe.getOnlineHomes().isEmpty());
        assertTrue(safe.getOnlineHomes().isEmpty());
        assertEquals(3, reports.get());
    }

    @SuppressWarnings("unchecked")
    private <T> T synthetic(Class<T> type) {
        return (T) Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("toString")) return "synthetic-" + type.getSimpleName();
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

    private static final class FailingEssentialsIntegration implements EssentialsIntegration {

        @Override
        public String getId() {
            return "failing";
        }

        @Override
        public boolean canFly(Player player) {
            throw new IllegalStateException("synthetic flight failure");
        }

        @Override
        public boolean handleTeleport(Player player, Location location) {
            throw new IllegalStateException("synthetic teleport failure");
        }

        @Override
        public boolean isVanished(Player player) {
            throw new IllegalStateException("synthetic vanish failure");
        }

        @Override
        public java.util.Collection<com.massivecraft.factions.integration.essentials.EssentialsHome> getOnlineHomes() {
            throw new IllegalStateException("synthetic home failure");
        }

        @Override
        public String getIntegrationName() {
            return "Failing";
        }
    }
}
