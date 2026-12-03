package com.massivecraft.factions.integration.economy;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.UUID;

public interface EconomyIntegration extends IntegrationAdapter {

    String getIntegrationName();

    String format(double amount);

    double getBalance(OfflinePlayer player);

    double getBalance(Player player);

    double getBalance(FPlayer player);

    double getBalance(String account);

    String getFriendlyBalance(UUID uuid);

    String getFriendlyBalance(FPlayer player);

    boolean hasAccount(String account);

    boolean hasAccount(OfflinePlayer account);

    boolean deposit(OfflinePlayer account, double amount);

    boolean deposit(String account, double amount);

    boolean withdraw(String account, double amount);

    boolean withdraw(OfflinePlayer account, double amount);

    boolean setBalance(String account, double amount);

    boolean modifyBalance(String account, double delta);

    boolean hasAtLeast(Player player, double delta);

    boolean hasAtLeast(OfflinePlayer player, double delta);

    boolean hasAtLeast(EconomyParticipator economyParticipator, double delta);

    boolean hasAtLeast(EconomyParticipator economyParticipator, double delta, String reason);

    boolean modifyMoney(EconomyParticipator economyParticipator, double delta);

    boolean modifyMoney(EconomyParticipator economyParticipator, double delta, String reason, String detail);

    boolean transferMoney(EconomyParticipator invoker, EconomyParticipator from,
                          EconomyParticipator to, double amount);

    boolean transferMoney(EconomyParticipator invoker, EconomyParticipator from,
                          EconomyParticipator to, double amount, boolean notify);

    @Override
    default String getName() {
        return getIntegrationName();
    }
}
