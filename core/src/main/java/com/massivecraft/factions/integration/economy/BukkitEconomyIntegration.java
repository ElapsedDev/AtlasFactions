package com.massivecraft.factions.integration.economy;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.relation.RelationUtil;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

final class BukkitEconomyIntegration implements EconomyIntegration {

    private final EconomyProvider provider;
    private final DecimalFormat format;
    private final Logger logger;

    BukkitEconomyIntegration(EconomyProvider provider, Logger logger) {
        this.provider = Objects.requireNonNull(provider, "provider");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.format = createFormat();
    }

    @Override
    public String getId() {
        return provider.getId();
    }

    @Override
    public String getIntegrationName() {
        return provider.getName();
    }

    @Override
    public String format(double amount) {
        synchronized (format) {
            return format.format(amount);
        }
    }

    @Override
    public double getBalance(OfflinePlayer player) {
        return player == null ? 0 : provider.getBalance(player);
    }

    @Override
    public double getBalance(Player player) {
        return getBalance((OfflinePlayer) player);
    }

    @Override
    public double getBalance(FPlayer player) {
        AccountReference account = resolve(player);
        return account == null ? 0 : account.getBalance(provider);
    }

    @Override
    public double getBalance(String account) {
        return account == null || account.trim().isEmpty() ? 0 : provider.getBalance(account);
    }

    @Override
    public String getFriendlyBalance(UUID uuid) {
        if (uuid == null) return format(0);

        OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
        if (offline.getName() == null) return "0";
        return format(getBalance(offline));
    }

    @Override
    public String getFriendlyBalance(FPlayer player) {
        if (player == null || !isUuid(player.getId())) return format(0);
        return getFriendlyBalance(UUID.fromString(player.getId()));
    }

    @Override
    public boolean hasAccount(String account) {
        return account != null && !account.trim().isEmpty() && provider.hasAccount(account);
    }

    @Override
    public boolean hasAccount(OfflinePlayer account) {
        return account != null && provider.hasAccount(account);
    }

    @Override
    public boolean deposit(OfflinePlayer account, double amount) {
        return account != null && validAmount(amount)
                && provider.deposit(account, amount).isSuccessful();
    }

    @Override
    public boolean deposit(String account, double amount) {
        return account != null && !account.trim().isEmpty() && validAmount(amount)
                && provider.deposit(account, amount).isSuccessful();
    }

    @Override
    public boolean withdraw(String account, double amount) {
        return account != null && !account.trim().isEmpty() && validAmount(amount)
                && provider.withdraw(account, amount).isSuccessful();
    }

    @Override
    public boolean withdraw(OfflinePlayer account, double amount) {
        return account != null && validAmount(amount)
                && provider.withdraw(account, amount).isSuccessful();
    }

    @Override
    public boolean setBalance(String account, double amount) {
        if (account == null || account.trim().isEmpty() || !Double.isFinite(amount)) return false;

        double current = getBalance(account);
        if (!Double.isFinite(current)) return false;
        if (current == amount) return true;
        return current > amount
                ? withdraw(account, current - amount)
                : deposit(account, amount - current);
    }

    @Override
    public boolean modifyBalance(String account, double delta) {
        if (!Double.isFinite(delta)) return false;
        if (delta == 0) return true;
        return delta < 0 ? withdraw(account, -delta) : deposit(account, delta);
    }

    @Override
    public boolean hasAtLeast(Player player, double delta) {
        return hasAtLeast((OfflinePlayer) player, delta);
    }

    @Override
    public boolean hasAtLeast(OfflinePlayer player, double delta) {
        return player != null && validAmount(delta) && getBalance(player) >= delta;
    }

    @Override
    public boolean hasAtLeast(EconomyParticipator economyParticipator, double delta) {
        return hasAtLeast(economyParticipator, delta, null);
    }

    @Override
    public boolean hasAtLeast(EconomyParticipator economyParticipator, double delta, String reason) {
        if (!validAmount(delta)) return false;

        AccountReference account = resolve(economyParticipator);
        return account != null && account.getBalance(provider) >= delta;
    }

    @Override
    public boolean modifyMoney(EconomyParticipator economyParticipator, double delta) {
        return modifyMoney(economyParticipator, delta, null, null);
    }

    @Override
    public boolean modifyMoney(EconomyParticipator economyParticipator, double delta,
                               String reason, String detail) {
        if (!Double.isFinite(delta)) return false;
        if (delta == 0) return true;

        AccountReference account = resolve(economyParticipator);
        if (account == null) return false;

        if (delta > 0) return account.deposit(provider, delta).isSuccessful();

        double withdrawal = -delta;
        return account.getBalance(provider) >= withdrawal
                && account.withdraw(provider, withdrawal).isSuccessful();
    }

    @Override
    public boolean transferMoney(EconomyParticipator invoker, EconomyParticipator from,
                                 EconomyParticipator to, double amount) {
        return transferMoney(invoker, from, to, amount, true);
    }

    @Override
    public boolean transferMoney(EconomyParticipator invoker, EconomyParticipator from,
                                 EconomyParticipator to, double amount, boolean notify) {
        if (!Double.isFinite(amount) || from == null || to == null) return false;

        if (amount < 0) {
            amount = -amount;
            EconomyParticipator originalFrom = from;
            from = to;
            to = originalFrom;
        }

        if (!validAmount(amount) || !canControl(invoker, from)) return false;
        if (amount == 0) return true;

        AccountReference source = resolve(from);
        AccountReference destination = resolve(to);
        if (source == null || destination == null || source.getBalance(provider) < amount) return false;

        EconomyTransactionResult withdrawal = source.withdraw(provider, amount);
        if (!withdrawal.isSuccessful()) return false;

        EconomyTransactionResult deposit = destination.deposit(provider, amount);
        if (deposit.isSuccessful()) return true;

        EconomyTransactionResult refund = source.deposit(provider, amount);
        if (!refund.isSuccessful()) {
            logger.log(
                    Level.SEVERE,
                    "Economy transfer refund failed after destination deposit failure. Provider={0}, "
                            + "source={1}, destination={2}, amount={3}, depositError={4}, refundError={5}",
                    new Object[]{
                            provider.getId(), source.describe(), destination.describe(), amount,
                            deposit.getError(), refund.getError()
                    }
            );
        }

        return false;
    }

    @Override
    public void close() {
        provider.close();
    }

    private boolean canControl(EconomyParticipator invoker, EconomyParticipator target) {
        Faction invokerFaction = RelationUtil.getFaction(invoker);
        Faction targetFaction = RelationUtil.getFaction(target);

        if (invokerFaction == null) return true;

        if (invoker instanceof FPlayer) {
            FPlayer fPlayer = (FPlayer) invoker;
            if (fPlayer.isAdminBypassing()) return true;

            Player player = fPlayer.getPlayer();
            if (player != null && Permission.MONEY_WITHDRAW_ANY.has(player)) return true;
        }

        if (invoker == target) return true;
        if (invoker == invokerFaction && invokerFaction == targetFaction) return true;

        return invoker instanceof FPlayer
                && target instanceof Faction
                && invokerFaction == targetFaction
                && ((FPlayer) invoker).getRole().value >= Role.MODERATOR.value;
    }

    private AccountReference resolve(EconomyParticipator participator) {
        if (participator == null) return null;

        String accountId = participator.getAccountId();
        if (accountId == null || accountId.trim().isEmpty()) return null;

        if (!isUuid(accountId)) return AccountReference.named(accountId);

        OfflinePlayer player = Bukkit.getOfflinePlayer(UUID.fromString(accountId));
        return player.getName() == null ? null : AccountReference.player(player);
    }

    private DecimalFormat createFormat() {
        try {
            return new DecimalFormat(TL.ECON_FORMAT.toString());
        } catch (IllegalArgumentException ignored) {
            logger.warning("Invalid economy format; using #,##0.00.");
            return new DecimalFormat("#,##0.00");
        }
    }

    private static boolean validAmount(double amount) {
        return Double.isFinite(amount) && amount >= 0;
    }

    static boolean isUuid(String value) {
        if (value == null) return false;

        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private static final class AccountReference {

        private final String account;
        private final OfflinePlayer player;

        private AccountReference(String account, OfflinePlayer player) {
            this.account = account;
            this.player = player;
        }

        private static AccountReference named(String account) {
            return new AccountReference(account, null);
        }

        private static AccountReference player(OfflinePlayer player) {
            return new AccountReference(null, player);
        }

        private double getBalance(EconomyProvider provider) {
            return player == null ? provider.getBalance(account) : provider.getBalance(player);
        }

        private EconomyTransactionResult deposit(EconomyProvider provider, double amount) {
            return player == null ? provider.deposit(account, amount) : provider.deposit(player, amount);
        }

        private EconomyTransactionResult withdraw(EconomyProvider provider, double amount) {
            return player == null ? provider.withdraw(account, amount) : provider.withdraw(player, amount);
        }

        private String describe() {
            return player == null ? account : player.getUniqueId().toString();
        }
    }
}
