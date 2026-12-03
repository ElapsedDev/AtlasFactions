package com.massivecraft.factions.integration.economy;

import com.massivecraft.factions.relation.Relation;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EconomyIntegrationSafetyTest {

    @Test
    void unavailableIntegrationRejectsWritesAndReturnsZero() {
        EconomyIntegration unavailable = new EconomyDisabled();

        assertEquals(0, unavailable.getBalance("faction-test"));
        assertFalse(unavailable.deposit("faction-test", 10));
        assertFalse(unavailable.withdraw("faction-test", 10));
    }

    @Test
    void preservesEstablishedEconomyHookMethodDescriptors() throws NoSuchMethodException {
        assertSame(void.class, EconomyHook.class.getDeclaredMethod("integrate").getReturnType());
        assertSame(
                EconomyIntegration.class,
                EconomyHook.class.getDeclaredMethod("getInstance").getReturnType()
        );
    }

    @Test
    void transferRefundsSourceWhenDestinationDepositFails() {
        MemoryEconomyProvider provider = new MemoryEconomyProvider();
        provider.balances.put("source", 50D);
        provider.failedDeposit = "destination";

        EconomyIntegration economy = new BukkitEconomyIntegration(provider, Logger.getAnonymousLogger());
        boolean transferred = economy.transferMoney(
                null,
                new NamedParticipator("source"),
                new NamedParticipator("destination"),
                20,
                false
        );

        assertFalse(transferred);
        assertEquals(50D, provider.balances.get("source"));
        assertEquals(0D, provider.balances.getOrDefault("destination", 0D));
        assertEquals(2, provider.depositCalls);
    }

    @Test
    void shortModifyMoneyOverloadPerformsTheTransactionAndRejectsInvalidAmounts() {
        MemoryEconomyProvider provider = new MemoryEconomyProvider();
        EconomyIntegration economy = new BukkitEconomyIntegration(provider, Logger.getAnonymousLogger());
        NamedParticipator account = new NamedParticipator("faction-test");

        assertTrue(economy.modifyMoney(account, 25));
        assertEquals(25D, provider.balances.get("faction-test"));
        assertFalse(economy.deposit("faction-test", Double.NaN));
        assertFalse(economy.withdraw("faction-test", -1));
        assertEquals(1, provider.depositCalls);
    }

    @Test
    void runtimeProviderFailuresRejectOperationsAndLogOncePerOperation() {
        AtomicInteger reports = new AtomicInteger();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                reports.incrementAndGet();
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });

        EconomyIntegration integration = new SafeEconomyIntegration(
                new BukkitEconomyIntegration(new FailingEconomyProvider(), logger),
                logger
        );

        assertEquals(0, integration.getBalance("test"));
        assertEquals(0, integration.getBalance("test"));
        assertFalse(integration.deposit("test", 10));
        assertFalse(integration.deposit("test", 10));
        assertEquals(2, reports.get());
    }

    private static final class NamedParticipator implements EconomyParticipator {

        private final String accountId;

        private NamedParticipator(String accountId) {
            this.accountId = accountId;
        }

        @Override
        public String getAccountId() {
            return accountId;
        }

        @Override
        public String describeTo(com.massivecraft.factions.relation.RelationParticipator that) {
            return accountId;
        }

        @Override
        public String describeTo(com.massivecraft.factions.relation.RelationParticipator that, boolean ucfirst) {
            return accountId;
        }

        @Override
        public Relation getRelationTo(com.massivecraft.factions.relation.RelationParticipator that) {
            return Relation.NEUTRAL;
        }

        @Override
        public Relation getRelationTo(com.massivecraft.factions.relation.RelationParticipator that,
                                      boolean ignorePeaceful) {
            return Relation.NEUTRAL;
        }

        @Override
        public ChatColor getColorTo(com.massivecraft.factions.relation.RelationParticipator to) {
            return ChatColor.WHITE;
        }
    }

    private static class MemoryEconomyProvider implements EconomyProvider {

        private final Map<String, Double> balances = new HashMap<>();
        private String failedDeposit;
        private int depositCalls;

        @Override
        public String getId() {
            return "memory";
        }

        @Override
        public String getName() {
            return "Memory";
        }

        @Override
        public boolean hasAccount(String account) {
            return balances.containsKey(account);
        }

        @Override
        public boolean hasAccount(OfflinePlayer account) {
            return false;
        }

        @Override
        public double getBalance(String account) {
            return balances.getOrDefault(account, 0D);
        }

        @Override
        public double getBalance(OfflinePlayer account) {
            return 0;
        }

        @Override
        public EconomyTransactionResult deposit(String account, double amount) {
            depositCalls++;
            if (account.equals(failedDeposit)) {
                return EconomyTransactionResult.failure(amount, getBalance(account), "synthetic deposit failure");
            }

            double balance = getBalance(account) + amount;
            balances.put(account, balance);
            return EconomyTransactionResult.success(amount, balance);
        }

        @Override
        public EconomyTransactionResult deposit(OfflinePlayer account, double amount) {
            return EconomyTransactionResult.failure(amount, 0, "unsupported");
        }

        @Override
        public EconomyTransactionResult withdraw(String account, double amount) {
            double balance = getBalance(account);
            if (balance < amount) {
                return EconomyTransactionResult.failure(amount, balance, "insufficient funds");
            }

            balance -= amount;
            balances.put(account, balance);
            return EconomyTransactionResult.success(amount, balance);
        }

        @Override
        public EconomyTransactionResult withdraw(OfflinePlayer account, double amount) {
            return EconomyTransactionResult.failure(amount, 0, "unsupported");
        }
    }

    private static final class FailingEconomyProvider extends MemoryEconomyProvider {

        @Override
        public double getBalance(String account) {
            throw new IllegalStateException("synthetic balance failure");
        }

        @Override
        public EconomyTransactionResult deposit(String account, double amount) {
            throw new IllegalStateException("synthetic deposit failure");
        }
    }
}
