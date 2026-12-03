package com.massivecraft.factions.integration.printer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;

class PrinterIntegrationSafetyTest {

    @Test
    void hookReturnsTheNeutralContract() throws Exception {
        assertSame(
                PrinterIntegration.class,
                PrinterHook.class.getDeclaredMethod("getInstance").getReturnType()
        );
    }
}
