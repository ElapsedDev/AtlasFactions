package com.massivecraft.factions.integration.placeholders;

import org.bukkit.OfflinePlayer;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SafePlaceholderIntegration implements PlaceholderIntegration {

    private final PlaceholderIntegration delegate;
    private final Logger logger;
    private final AtomicBoolean failureReported = new AtomicBoolean();

    SafePlaceholderIntegration(PlaceholderIntegration delegate, Logger logger) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public String getId() {
        return delegate.getId();
    }

    @Override
    public String replace(OfflinePlayer player, String text) {
        if (text == null || player == null) return text;

        try {
            String replaced = delegate.replace(player, text);
            return replaced == null ? text : replaced;
        } catch (RuntimeException | LinkageError failure) {
            reportOnce("Placeholder replacement failed; the original text will be used", failure);
            return text;
        }
    }

    @Override
    public boolean isRegistered() {
        try {
            return delegate.isRegistered();
        } catch (RuntimeException | LinkageError failure) {
            reportOnce("Placeholder registration state could not be read", failure);
            return false;
        }
    }

    @Override
    public String getIntegrationName() {
        return delegate.getIntegrationName();
    }

    @Override
    public void close() {
        delegate.close();
    }

    private void reportOnce(String detail, Throwable failure) {
        if (failureReported.compareAndSet(false, true)) {
            logger.log(Level.WARNING, detail + " (provider: " + delegate.getId() + ")", failure);
        }
    }
}
