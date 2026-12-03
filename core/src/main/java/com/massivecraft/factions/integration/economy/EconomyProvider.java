package com.massivecraft.factions.integration.economy;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.OfflinePlayer;

public interface EconomyProvider extends IntegrationAdapter {

    boolean hasAccount(String account);

    boolean hasAccount(OfflinePlayer account);

    double getBalance(String account);

    double getBalance(OfflinePlayer account);

    EconomyTransactionResult deposit(String account, double amount);

    EconomyTransactionResult deposit(OfflinePlayer account, double amount);

    EconomyTransactionResult withdraw(String account, double amount);

    EconomyTransactionResult withdraw(OfflinePlayer account, double amount);
}
