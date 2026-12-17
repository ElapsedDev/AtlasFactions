package com.massivecraft.factions.integration.spawners;

import org.bukkit.Location;
import org.bukkit.block.Block;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SafeSpawnerIntegration implements SpawnerIntegration {

    private final SpawnerIntegration delegate;
    private final Logger logger;
    private final AtomicBoolean reportedFailure;

    SafeSpawnerIntegration(SpawnerIntegration delegate, Logger logger) {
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
    public int getSpawnerStackCount(Location location) {
        if (location == null) return 1;

        try {
            return normalize(delegate.getSpawnerStackCount(location));
        } catch (RuntimeException | LinkageError failure) {
            report(failure);
            return 1;
        }
    }

    @Override
    public int readStackCountForScan(Location location) {
        try {
            return delegate.readStackCountForScan(location);
        } catch (LinkageError failure) {
            // The scan will retry and report failures. Never substitute the gameplay fallback here.
            throw new IllegalStateException("Cannot read spawner stack from " + delegate.getId(), failure);
        }
    }

    @Override
    public int getSpawnerStackCount(Block block) {
        if (block == null) return 1;

        try {
            return normalize(delegate.getSpawnerStackCount(block));
        } catch (RuntimeException | LinkageError failure) {
            report(failure);
            return 1;
        }
    }

    @Override
    public void close() {
        delegate.close();
    }

    private int normalize(int amount) {
        return Math.max(1, amount);
    }

    private void report(Throwable failure) {
        if (!reportedFailure.compareAndSet(false, true)) return;

        logger.log(
                Level.SEVERE,
                "Spawner integration " + delegate.getId()
                        + " failed during a stack-count lookup; AtlasFactions used a count of one.",
                failure
        );
    }
}
