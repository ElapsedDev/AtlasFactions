package com.massivecraft.factions.integration.placeholders;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.OfflinePlayer;

public interface PlaceholderIntegration extends IntegrationAdapter {

    String replace(OfflinePlayer player, String text);

    boolean isRegistered();

    String getIntegrationName();

    @Override
    default String getName() {
        return getIntegrationName();
    }
}
