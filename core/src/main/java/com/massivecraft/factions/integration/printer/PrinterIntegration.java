package com.massivecraft.factions.integration.printer;

import com.massivecraft.factions.integration.IntegrationAdapter;

public interface PrinterIntegration extends IntegrationAdapter {

    String getIntegrationName();

    @Override
    default String getName() {
        return getIntegrationName();
    }
}
