package com.massivecraft.factions.integration.printermode.v1;

import com.massivecraft.factions.integration.printer.PrinterPolicy;
import me.elapsed.plugin.printer.events.PrinterModeEnableEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

final class PrinterModeV1Listener implements Listener {

    private final PrinterPolicy policy;
    private final Logger logger;
    private final AtomicBoolean reportedFailure;

    PrinterModeV1Listener(PrinterPolicy policy, Logger logger) {
        this.policy = policy;
        this.logger = logger;
        this.reportedFailure = new AtomicBoolean();
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrinterEnable(PrinterModeEnableEvent event) {
        try {
            Player player = event.getPlayer();
            if (player == null || policy.shouldCancelPrinter(player)) {
                event.setCancelled(true);
            }
        } catch (RuntimeException | LinkageError failure) {
            event.setCancelled(true);
            report(failure);
        }
    }

    private void report(Throwable failure) {
        if (!reportedFailure.compareAndSet(false, true)) return;

        logger.log(
                Level.SEVERE,
                "PrinterMode policy failed while enabling printer; the event was cancelled safely.",
                failure
        );
    }
}
