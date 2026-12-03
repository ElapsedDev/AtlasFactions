package com.massivecraft.factions.commands.bank;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.integration.economy.EconomyIntegration;
import org.bukkit.OfflinePlayer;

final class FactionBankTransfers {

    private FactionBankTransfers() {}

    static boolean deposit(Faction bank, OfflinePlayer player, double amount, EconomyIntegration economy) {
        if (!Double.isFinite(amount) || amount <= 0 || !economy.withdraw(player, amount)) return false;
        synchronized (bank) {
            bank.depositMoney(amount);
        }
        return true;
    }

    static boolean withdraw(Faction bank, OfflinePlayer player, double amount, EconomyIntegration economy) {
        if (!Double.isFinite(amount) || amount <= 0) return false;
        synchronized (bank) {
            if (bank.getBalance() < amount) return false;
            bank.withdrawMoney(amount);
        }
        if (economy.deposit(player, amount)) return true;
        synchronized (bank) {
            bank.depositMoney(amount);
        }
        return false;
    }
}
