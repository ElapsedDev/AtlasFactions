package com.massivecraft.factions.integration.printer;


final class UnavailablePrinterIntegration implements PrinterIntegration {

    @Override
    public String getId() {
        return "unavailable";
    }

    @Override
    public String getIntegrationName() {
        return "Unavailable";
    }
}
