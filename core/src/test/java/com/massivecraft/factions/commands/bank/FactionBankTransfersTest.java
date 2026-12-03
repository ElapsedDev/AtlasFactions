package com.massivecraft.factions.commands.bank;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.integration.economy.EconomyDisabled;
import com.massivecraft.factions.integration.economy.EconomyIntegration;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

class FactionBankTransfersTest {

    private double balance = 3.75;
    private final Faction bank = (Faction) Proxy.newProxyInstance(Faction.class.getClassLoader(),
            new Class<?>[]{Faction.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getBalance": return balance;
                    case "depositMoney": balance += (double) args[0]; return null;
                    case "withdrawMoney": balance -= (double) args[0]; return null;
                    default: throw new AssertionError(method);
                }
            });

    @Test
    void rejectedTransfersPreserveTheOriginalBankBalance() {
        EconomyIntegration unavailable = new EconomyDisabled();
        assertFalse(FactionBankTransfers.deposit(bank, null, 1.25, unavailable));
        assertEquals(3.75, balance);
        assertFalse(FactionBankTransfers.withdraw(bank, null, 3.75, unavailable));
        assertEquals(3.75, balance);
    }

    @Test
    void paysTheExactFractionalAmountAndChecksTheAvailableBalance() {
        EconomyIntegration provider = (EconomyIntegration) Proxy.newProxyInstance(
                EconomyIntegration.class.getClassLoader(), new Class<?>[]{EconomyIntegration.class},
                (proxy, method, args) -> {
                    assertEquals("deposit", method.getName());
                    assertEquals(3.75, (double) args[1]);
                    assertEquals(0, balance);
                    return true;
                });
        assertFalse(FactionBankTransfers.withdraw(bank, null, 4, provider));
        assertTrue(FactionBankTransfers.withdraw(bank, null, 3.75, provider));
        assertEquals(0, balance);
    }
}
