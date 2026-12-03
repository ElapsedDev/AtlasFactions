package com.massivecraft.factions.integration.spawners.atlas.v1;

import com.massivecraft.factions.integration.spawners.SpawnerEventHandler;
import me.elapsed.plugin.mobstacker.database.Config;
import me.elapsed.plugin.mobstacker.events.EntityStackDeathEvent;
import me.elapsed.plugin.mobstacker.events.EntityStackEvent;
import me.elapsed.plugin.mobstacker.events.SpawnerStackEvent;
import me.elapsed.plugin.mobstacker.objects.LootDrop;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

final class AtlasStackerV1Listener implements Listener {

    private final SpawnerEventHandler eventHandler;
    private final Logger logger;
    private final AtomicBoolean reportedFailure;

    AtlasStackerV1Listener(SpawnerEventHandler eventHandler, Logger logger) {
        this.eventHandler = eventHandler;
        this.logger = logger;
        this.reportedFailure = new AtomicBoolean();
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityStack(EntityStackEvent event) {
        try {
            event.setAmount(eventHandler.adjustEntityStackAmount(event.getEntity(), event.getAmount()));
        } catch (RuntimeException | LinkageError failure) {
            report("entity-stack", failure);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawnerStack(SpawnerStackEvent event) {
        try {
            eventHandler.onSpawnerStack(event.getBlock(), event.getEntityType(), event.getAmount());
        } catch (RuntimeException | LinkageError failure) {
            report("spawner-stack", failure);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityStackDeath(EntityStackDeathEvent event) {
        try {
            int amount = event.getStackedMob() == null ? 1 : event.getStackedMob().getCount();
            eventHandler.onStackedEntityDeath(
                    event.getEntity(),
                    event.getAttacker(),
                    Math.max(1, amount),
                    getMaximumExperience(event.getEntity() == null ? null : event.getEntity().getType())
            );
        } catch (RuntimeException | LinkageError failure) {
            report("entity-stack-death", failure);
        }
    }

    private int getMaximumExperience(EntityType entityType) {
        if (entityType == null || Config.LOOT == null) return 0;

        LootDrop loot = Config.LOOT.get(entityType);
        return loot == null ? 0 : Math.max(0, loot.getMaxExp());
    }

    private void report(String operation, Throwable failure) {
        if (!reportedFailure.compareAndSet(false, true)) return;

        logger.log(
                Level.SEVERE,
                "AtlasStacker integration failed during " + operation
                        + " handling; AtlasFactions ignored the external event.",
                failure
        );
    }
}
