package com.massivecraft.factions.integration.economy.vault;

import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.economy.EconomyProvider;
import com.massivecraft.factions.integration.economy.EconomyTransactionResult;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Objects;

public final class VaultEconomyIntegration implements EconomyProvider {

    private final Economy economy;

    public VaultEconomyIntegration() {
        RegisteredServiceProvider<Economy> registration = Bukkit.getServicesManager()
                .getRegistration(Economy.class);

        if (registration == null || registration.getProvider() == null) {
            throw new IntegrationException("Vault has no registered economy provider");
        }

        this.economy = registration.getProvider();
        if (!economy.isEnabled()) {
            throw new IntegrationException("Vault's registered economy provider is disabled");
        }
    }

    @Override
    public String getId() {
        return "economy-vault-v1";
    }

    @Override
    public String getName() {
        return "Vault 1 (" + economy.getName() + ")";
    }

    @Override
    public boolean hasAccount(String account) {
        return economy.hasAccount(requireAccount(account));
    }

    @Override
    public boolean hasAccount(OfflinePlayer account) {
        return economy.hasAccount(Objects.requireNonNull(account, "account"));
    }

    @Override
    public double getBalance(String account) {
        return economy.getBalance(requireAccount(account));
    }

    @Override
    public double getBalance(OfflinePlayer account) {
        return economy.getBalance(Objects.requireNonNull(account, "account"));
    }

    @Override
    public EconomyTransactionResult deposit(String account, double amount) {
        return map(economy.depositPlayer(requireAccount(account), amount), amount);
    }

    @Override
    public EconomyTransactionResult deposit(OfflinePlayer account, double amount) {
        return map(economy.depositPlayer(Objects.requireNonNull(account, "account"), amount), amount);
    }

    @Override
    public EconomyTransactionResult withdraw(String account, double amount) {
        return map(economy.withdrawPlayer(requireAccount(account), amount), amount);
    }

    @Override
    public EconomyTransactionResult withdraw(OfflinePlayer account, double amount) {
        return map(economy.withdrawPlayer(Objects.requireNonNull(account, "account"), amount), amount);
    }

    private EconomyTransactionResult map(EconomyResponse response, double requestedAmount) {
        if (response == null) {
            return EconomyTransactionResult.failure(requestedAmount, 0, "Vault returned no transaction response");
        }

        if (response.transactionSuccess()) {
            return EconomyTransactionResult.success(response.amount, response.balance);
        }

        return EconomyTransactionResult.failure(response.amount, response.balance, response.errorMessage);
    }

    private String requireAccount(String account) {
        if (account == null || account.trim().isEmpty()) {
            throw new IllegalArgumentException("account must not be empty");
        }

        return account;
    }
}
