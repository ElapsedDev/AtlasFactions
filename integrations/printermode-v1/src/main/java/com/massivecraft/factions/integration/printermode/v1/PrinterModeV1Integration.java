package com.massivecraft.factions.integration.printermode.v1;

import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.printer.PrinterIntegration;
import com.massivecraft.factions.integration.printer.PrinterPolicy;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.logging.Logger;

public final class PrinterModeV1Integration implements PrinterIntegration {

    private static final String EXPECTED_MAIN_CLASS = "me.elapsed.plugin.printer.PrinterMode";

    private final PrinterModeV1Listener listener;
    private final String dependencyVersion;

    public PrinterModeV1Integration(
            Object dependency,
            String dependencyVersion,
            PrinterPolicy policy,
            Logger logger
    ) {
        if (!(dependency instanceof Plugin)
                || !dependency.getClass().getName().equals(EXPECTED_MAIN_CLASS)) {
            throw new IntegrationException("Detected PrinterMode plugin has an incompatible main class");
        }

        this.dependencyVersion = Objects.requireNonNull(dependencyVersion, "dependencyVersion");
        this.listener = new PrinterModeV1Listener(
                Objects.requireNonNull(policy, "policy"),
                Objects.requireNonNull(logger, "logger")
        );
        Bukkit.getPluginManager().registerEvents(listener, (Plugin) dependency);
    }

    @Override
    public String getId() {
        return "printermode-v1";
    }

    @Override
    public String getIntegrationName() {
        return "PrinterMode " + dependencyVersion;
    }

    @Override
    public void close() {
        HandlerList.unregisterAll(listener);
    }
}
