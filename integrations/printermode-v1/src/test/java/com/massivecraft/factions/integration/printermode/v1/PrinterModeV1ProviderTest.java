package com.massivecraft.factions.integration.printermode.v1;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.printer.PrinterPolicy;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrinterModeV1ProviderTest {

    private final PrinterModeV1Provider provider = new PrinterModeV1Provider();

    @Test
    void supportsEnabledPrinterModeFromOneSix() {
        assertFalse(provider.supports(new IntegrationEnvironment("PrinterMode", "1.5.9", true)));
        assertTrue(provider.supports(new IntegrationEnvironment("PrinterMode", "1.6-SNAPSHOT", true)));
        assertTrue(provider.supports(new IntegrationEnvironment("PrinterMode", "1.9.0", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("PrinterMode", "1.6", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("PrinterMode", "2.0", true)));
    }

    @Test
    void rejectsAnUnexpectedMainClass() {
        IntegrationContext context = new IntegrationContext(
                "atlasfactions",
                Logger.getAnonymousLogger(),
                new Object()
        ).withService(PrinterPolicy.class, player -> false);

        assertThrows(
                IntegrationException.class,
                () -> provider.create(
                        context,
                        new IntegrationEnvironment("PrinterMode", "1.6-SNAPSHOT", true)
                )
        );
    }
}
