package com.massivecraft.factions.integration.printermode.v1;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.PrinterIntegrationProvider;
import com.massivecraft.factions.integration.printer.PrinterIntegration;
import com.massivecraft.factions.integration.printer.PrinterPolicy;

public final class PrinterModeV1Provider implements PrinterIntegrationProvider {

    @Override
    public String getId() {
        return "printermode-v1";
    }

    @Override
    public String getDependencyName() {
        return "PrinterMode";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(IntegrationEnvironment environment) {
        return environment.isEnabled()
                && environment.getMajorVersion() == 1
                && environment.getMinorVersion() >= 6;
    }

    @Override
    public PrinterIntegration create(IntegrationContext context, IntegrationEnvironment environment) {
        return new PrinterModeV1Integration(
                context.getDependency(),
                environment.getDependencyVersion(),
                context.requireService(PrinterPolicy.class),
                context.getLogger()
        );
    }
}
