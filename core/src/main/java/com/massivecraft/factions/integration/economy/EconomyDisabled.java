package com.massivecraft.factions.integration.economy;

import com.massivecraft.factions.FPlayer;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.UUID;

public final class EconomyDisabled implements EconomyIntegration {

    @Override
    public String getIntegrationName() {
        return "Disabled";
    }

    @Override
    public String format(double amount) {
        return String.format(Locale.ROOT, "%.2f", amount);
    }

    @Override
    public double getBalance(OfflinePlayer player) {
        return 0;
    }

    @Override
    public double getBalance(Player player) {
        return 0;
    }

    @Override
    public double getBalance(FPlayer player) {
        return 0;
    }

    @Override
    public double getBalance(String account) {
        return 0;
    }

    @Override
    public String getFriendlyBalance(UUID uuid) {
        return format(0);
    }

    @Override
    public String getFriendlyBalance(FPlayer player) {
        return format(0);
    }

    @Override
    public boolean hasAccount(String account) {
        return false;
    }

    @Override
    public boolean hasAccount(OfflinePlayer account) {
        return false;
    }

    @Override
    public boolean deposit(OfflinePlayer account, double amount) {
        return false;
    }

    @Override
    public boolean deposit(String account, double amount) {
        return false;
    }

    @Override
    public boolean withdraw(String account, double amount) {
        return false;
    }

    @Override
    public boolean withdraw(OfflinePlayer account, double amount) {
        return false;
    }

    @Override
    public boolean setBalance(String account, double amount) {
        return false;
    }

    @Override
    public boolean modifyBalance(String account, double delta) {
        return false;
    }

    @Override
    public boolean hasAtLeast(Player player, double delta) {
        return false;
    }

    @Override
    public boolean hasAtLeast(OfflinePlayer player, double delta) {
        return false;
    }

    @Override
    public boolean hasAtLeast(EconomyParticipator economyParticipator, double delta) {
        return false;
    }

    @Override
    public boolean hasAtLeast(EconomyParticipator economyParticipator, double delta, String reason) {
        return false;
    }

    @Override
    public boolean modifyMoney(EconomyParticipator economyParticipator, double delta) {
        return false;
    }

    @Override
    public boolean modifyMoney(EconomyParticipator economyParticipator, double delta,
                               String reason, String detail) {
        return false;
    }

    @Override
    public boolean transferMoney(EconomyParticipator invoker, EconomyParticipator from,
                                 EconomyParticipator to, double amount) {
        return false;
    }

    @Override
    public boolean transferMoney(EconomyParticipator invoker, EconomyParticipator from,
                                 EconomyParticipator to, double amount, boolean notify) {
        return false;
    }
}
