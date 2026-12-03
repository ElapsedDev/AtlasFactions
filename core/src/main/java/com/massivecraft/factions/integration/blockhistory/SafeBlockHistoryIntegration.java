package com.massivecraft.factions.integration.blockhistory;

import org.bukkit.block.Block;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SafeBlockHistoryIntegration implements BlockHistoryIntegration {

    private final BlockHistoryIntegration delegate;
    private final Logger logger;
    private final AtomicBoolean reportedFailure;

    SafeBlockHistoryIntegration(BlockHistoryIntegration delegate, Logger logger) {
        this.delegate = delegate;
        this.logger = logger;
        this.reportedFailure = new AtomicBoolean();
    }

    @Override
    public String getId() {
        return delegate.getId();
    }

    @Override
    public String getIntegrationName() {
        return delegate.getIntegrationName();
    }

    @Override
    public List<BlockHistoryEntry> lookup(Block block, int time) {
        if (block == null || time < 0) return Collections.emptyList();

        try {
            List<BlockHistoryEntry> entries = delegate.lookup(block, time);
            return entries == null ? Collections.emptyList() : entries;
        } catch (RuntimeException | LinkageError failure) {
            report(failure);
            return Collections.emptyList();
        }
    }

    @Override
    public void close() {
        delegate.close();
    }

    private void report(Throwable failure) {
        if (!reportedFailure.compareAndSet(false, true)) return;

        logger.log(
                Level.SEVERE,
                "Block-history integration failed during lookup; AtlasFactions returned no history.",
                failure
        );
    }
}
