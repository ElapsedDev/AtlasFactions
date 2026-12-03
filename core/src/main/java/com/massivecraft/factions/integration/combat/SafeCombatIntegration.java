package com.massivecraft.factions.integration.combat;

import org.bukkit.entity.Player;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SafeCombatIntegration implements CombatIntegration {

    private final CombatIntegration delegate;
    private final Logger logger;
    private final AtomicBoolean reportedFailure;

    SafeCombatIntegration(CombatIntegration delegate, Logger logger) {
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
    public boolean inCombat(Player player) {
        if (player == null) return false;

        try {
            return delegate.inCombat(player);
        } catch (RuntimeException | LinkageError failure) {
            if (reportedFailure.compareAndSet(false, true)) {
                logger.log(
                        Level.SEVERE,
                        "Combat integration " + delegate.getId()
                                + " failed during combat-state lookup; AtlasFactions treated the player as tagged.",
                        failure
                );
            }
            return true;
        }
    }

    @Override
    public void close() {
        delegate.close();
    }
}
