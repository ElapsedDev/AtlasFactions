package com.massivecraft.factions.integration.placeholderapi.v2;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.placeholders.PlaceholderResolver;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceholderApiV2ProviderTest {

    private final PlaceholderApiV2Provider provider = new PlaceholderApiV2Provider();

    @Test
    void supportsEnabledPlaceholderApiTwoOnly() {
        assertTrue(provider.supports(new IntegrationEnvironment("PlaceholderAPI", "2.11.5", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("PlaceholderAPI", "2.11.5", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("PlaceholderAPI", "3.0.0", true)));
    }

    @Test
    void rejectsAPluginWithAnUnexpectedMainClass() {
        IntegrationEnvironment environment = new IntegrationEnvironment("PlaceholderAPI", "2.11.5", true);
        IntegrationContext context = new IntegrationContext(
                "atlasfactions",
                Logger.getAnonymousLogger(),
                new Object()
        ).withService(PlaceholderResolver.class, new StubResolver());

        assertThrows(IntegrationException.class, () -> provider.create(context, environment));
    }

    private static final class StubResolver implements PlaceholderResolver {

        @Override
        public String getIdentifier() {
            return "factionsuuid";
        }

        @Override
        public String getAuthor() {
            return "test";
        }

        @Override
        public String getVersion() {
            return "test";
        }

        @Override
        public String resolve(OfflinePlayer player, String placeholder) {
            return null;
        }

        @Override
        public String resolveRelational(Player first, Player second, String placeholder) {
            return null;
        }
    }
}
