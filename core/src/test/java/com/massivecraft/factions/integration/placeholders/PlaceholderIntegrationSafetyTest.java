package com.massivecraft.factions.integration.placeholders;

import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class PlaceholderIntegrationSafetyTest {

    @Test
    void unavailableIntegrationPreservesOriginalText() {
        PlaceholderIntegration unavailable = new UnavailablePlaceholderIntegration();

        assertEquals("Hello %player_name%", unavailable.replace(null, "Hello %player_name%"));
        assertFalse(unavailable.isRegistered());
        assertEquals("Bukkit", unavailable.getIntegrationName());
    }

    @Test
    void legacyManagerMethodsRemainAvailableWithoutPlaceholderApiTypes() throws Exception {
        ClipPlaceholderAPIManager manager = new ClipPlaceholderAPIManager();

        assertEquals("factionsuuid", manager.getIdentifier());
        assertEquals("drtshock", manager.getAuthor());
        assertEquals("", manager.onRequest(null, "faction_name"));
        assertEquals("", manager.onPlaceholderRequest(null, null, "relation"));
        assertSame(String.class, ClipPlaceholderAPIManager.class
                .getDeclaredMethod("onRequest", OfflinePlayer.class, String.class)
                .getReturnType());
    }

    @Test
    void runtimeProviderFailurePreservesTextAndLogsOnce() {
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

        PlaceholderIntegration safe = new SafePlaceholderIntegration(
                new FailingPlaceholderIntegration(),
                logger
        );
        OfflinePlayer player = syntheticOfflinePlayer();

        assertEquals("first %value%", safe.replace(player, "first %value%"));
        assertEquals("second %value%", safe.replace(player, "second %value%"));
        assertNull(safe.replace(player, null));
        assertEquals(1, reports.get());
    }

    private OfflinePlayer syntheticOfflinePlayer() {
        return (OfflinePlayer) Proxy.newProxyInstance(
                OfflinePlayer.class.getClassLoader(),
                new Class<?>[]{OfflinePlayer.class},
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

    private static final class FailingPlaceholderIntegration implements PlaceholderIntegration {

        @Override
        public String getId() {
            return "failing";
        }

        @Override
        public String replace(OfflinePlayer player, String text) {
            throw new IllegalStateException("synthetic placeholder failure");
        }

        @Override
        public boolean isRegistered() {
            return true;
        }

        @Override
        public String getIntegrationName() {
            return "Failing";
        }
    }
}
