package com.massivecraft.factions.integration.printermode.v1;

import me.elapsed.plugin.printer.events.PrinterModeEnableEvent;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrinterModeV1ListenerTest {

    @Test
    void appliesTheNeutralCancellationPolicy() {
        PrinterModeV1Listener allowed = new PrinterModeV1Listener(
                player -> false,
                Logger.getAnonymousLogger()
        );
        PrinterModeV1Listener denied = new PrinterModeV1Listener(
                player -> true,
                Logger.getAnonymousLogger()
        );
        PrinterModeEnableEvent allowedEvent = new PrinterModeEnableEvent(syntheticPlayer());
        PrinterModeEnableEvent deniedEvent = new PrinterModeEnableEvent(syntheticPlayer());

        allowed.onPrinterEnable(allowedEvent);
        denied.onPrinterEnable(deniedEvent);

        assertFalse(allowedEvent.isCancelled());
        assertTrue(deniedEvent.isCancelled());
    }

    @Test
    void policyFailureCancelsSafelyAndLogsOnce() {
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
        PrinterModeV1Listener listener = new PrinterModeV1Listener(
                player -> {
                    throw new IllegalStateException("synthetic policy failure");
                },
                logger
        );
        PrinterModeEnableEvent first = new PrinterModeEnableEvent(syntheticPlayer());
        PrinterModeEnableEvent second = new PrinterModeEnableEvent(syntheticPlayer());

        listener.onPrinterEnable(first);
        listener.onPrinterEnable(second);

        assertTrue(first.isCancelled());
        assertTrue(second.isCancelled());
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
}
