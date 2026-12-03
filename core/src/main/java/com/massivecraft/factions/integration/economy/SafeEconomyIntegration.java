package com.massivecraft.factions.integration.economy;

import com.massivecraft.factions.FPlayer;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SafeEconomyIntegration implements EconomyIntegration {

    private final EconomyIntegration delegate;
    private final Logger logger;
    private final Set<String> reportedOperations;

    SafeEconomyIntegration(EconomyIntegration delegate, Logger logger) {
        this.delegate = delegate;
        this.logger = logger;
        this.reportedOperations = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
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
    public String format(double amount) {
        try {
            return delegate.format(amount);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("format", failure);
            return String.format(java.util.Locale.ROOT, "%.2f", amount);
        }
    }

    @Override
    public double getBalance(OfflinePlayer player) {
        try {
            return validBalance(delegate.getBalance(player));
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("offline-player balance", failure);
            return 0;
        }
    }

    @Override
    public double getBalance(Player player) {
        try {
            return validBalance(delegate.getBalance(player));
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("player balance", failure);
            return 0;
        }
    }

    @Override
    public double getBalance(FPlayer player) {
        try {
            return validBalance(delegate.getBalance(player));
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("faction-player balance", failure);
            return 0;
        }
    }

    @Override
    public double getBalance(String account) {
        try {
            return validBalance(delegate.getBalance(account));
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("named-account balance", failure);
            return 0;
        }
    }

    @Override
    public String getFriendlyBalance(UUID uuid) {
        try {
            String result = delegate.getFriendlyBalance(uuid);
            return result == null ? "0.00" : result;
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("friendly UUID balance", failure);
            return "0.00";
        }
    }

    @Override
    public String getFriendlyBalance(FPlayer player) {
        try {
            String result = delegate.getFriendlyBalance(player);
            return result == null ? "0.00" : result;
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("friendly faction-player balance", failure);
            return "0.00";
        }
    }

    @Override
    public boolean hasAccount(String account) {
        try {
            return delegate.hasAccount(account);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("named-account lookup", failure);
            return false;
        }
    }

    @Override
    public boolean hasAccount(OfflinePlayer account) {
        try {
            return delegate.hasAccount(account);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("player-account lookup", failure);
            return false;
        }
    }

    @Override
    public boolean deposit(OfflinePlayer account, double amount) {
        try {
            return delegate.deposit(account, amount);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("player deposit", failure);
            return false;
        }
    }

    @Override
    public boolean deposit(String account, double amount) {
        try {
            return delegate.deposit(account, amount);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("named-account deposit", failure);
            return false;
        }
    }

    @Override
    public boolean withdraw(String account, double amount) {
        try {
            return delegate.withdraw(account, amount);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("named-account withdrawal", failure);
            return false;
        }
    }

    @Override
    public boolean withdraw(OfflinePlayer account, double amount) {
        try {
            return delegate.withdraw(account, amount);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("player withdrawal", failure);
            return false;
        }
    }

    @Override
    public boolean setBalance(String account, double amount) {
        try {
            return delegate.setBalance(account, amount);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("balance replacement", failure);
            return false;
        }
    }

    @Override
    public boolean modifyBalance(String account, double delta) {
        try {
            return delegate.modifyBalance(account, delta);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("balance modification", failure);
            return false;
        }
    }

    @Override
    public boolean hasAtLeast(Player player, double delta) {
        try {
            return delegate.hasAtLeast(player, delta);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("player affordability", failure);
            return false;
        }
    }

    @Override
    public boolean hasAtLeast(OfflinePlayer player, double delta) {
        try {
            return delegate.hasAtLeast(player, delta);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("offline-player affordability", failure);
            return false;
        }
    }

    @Override
    public boolean hasAtLeast(EconomyParticipator economyParticipator, double delta) {
        try {
            return delegate.hasAtLeast(economyParticipator, delta);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("participant affordability", failure);
            return false;
        }
    }

    @Override
    public boolean hasAtLeast(EconomyParticipator economyParticipator, double delta, String reason) {
        try {
            return delegate.hasAtLeast(economyParticipator, delta, reason);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("described participant affordability", failure);
            return false;
        }
    }

    @Override
    public boolean modifyMoney(EconomyParticipator economyParticipator, double delta) {
        try {
            return delegate.modifyMoney(economyParticipator, delta);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("participant balance modification", failure);
            return false;
        }
    }

    @Override
    public boolean modifyMoney(EconomyParticipator economyParticipator, double delta,
                               String reason, String detail) {
        try {
            return delegate.modifyMoney(economyParticipator, delta, reason, detail);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("described participant balance modification", failure);
            return false;
        }
    }

    @Override
    public boolean transferMoney(EconomyParticipator invoker, EconomyParticipator from,
                                 EconomyParticipator to, double amount) {
        try {
            return delegate.transferMoney(invoker, from, to, amount);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("participant transfer", failure);
            return false;
        }
    }

    @Override
    public boolean transferMoney(EconomyParticipator invoker, EconomyParticipator from,
                                 EconomyParticipator to, double amount, boolean notify) {
        try {
            return delegate.transferMoney(invoker, from, to, amount, notify);
        } catch (RuntimeException | LinkageError failure) {
            reportFailure("notified participant transfer", failure);
            return false;
        }
    }

    @Override
    public void close() {
        delegate.close();
    }

    private double validBalance(double balance) {
        return Double.isFinite(balance) ? balance : 0;
    }

    private void reportFailure(String operation, Throwable failure) {
        if (!reportedOperations.add(operation)) return;

        logger.log(
                Level.SEVERE,
                "Economy integration " + delegate.getId() + " failed during " + operation
                        + "; AtlasFactions rejected the economy operation.",
                failure
        );
    }
}
