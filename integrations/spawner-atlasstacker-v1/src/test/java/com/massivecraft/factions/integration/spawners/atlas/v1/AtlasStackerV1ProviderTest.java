package com.massivecraft.factions.integration.spawners.atlas.v1;

import com.massivecraft.factions.integration.IntegrationContext;
import com.massivecraft.factions.integration.IntegrationEnvironment;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.spawners.SpawnerEventHandler;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtlasStackerV1ProviderTest {

    private final AtlasStackerV1Provider provider = new AtlasStackerV1Provider();

    @Test
    void supportsEnabledMobStackerOneOnly() {
        assertTrue(provider.supports(new IntegrationEnvironment("MobStacker", "1.0-SNAPSHOT", true)));
        assertFalse(provider.supports(new IntegrationEnvironment("MobStacker", "1.0-SNAPSHOT", false)));
        assertFalse(provider.supports(new IntegrationEnvironment("MobStacker", "2.0.0", true)));
    }

    @Test
    void rejectsAnUnexpectedMainClass() {
        IntegrationContext context = new IntegrationContext(
                "atlasfactions",
                Logger.getAnonymousLogger(),
                new Object()
        ).withService(SpawnerEventHandler.class, new NoOpSpawnerEventHandler());

        assertThrows(
                IntegrationException.class,
                () -> provider.create(
                        context,
                        new IntegrationEnvironment("MobStacker", "1.0-SNAPSHOT", true)
                )
        );
    }

    private static final class NoOpSpawnerEventHandler implements SpawnerEventHandler {

        @Override
        public int adjustEntityStackAmount(Entity entity, int amount) {
            return amount;
        }

        @Override
        public void onSpawnerStack(Block block, EntityType entityType, int amount) {}

        @Override
        public void onStackedEntityDeath(
                Entity entity,
                Entity attacker,
                int amount,
                int maximumExperience
        ) {}
    }
}
