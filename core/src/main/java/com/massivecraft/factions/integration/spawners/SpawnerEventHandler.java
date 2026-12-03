package com.massivecraft.factions.integration.spawners;

import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

public interface SpawnerEventHandler {

    int adjustEntityStackAmount(Entity entity, int amount);

    void onSpawnerStack(Block block, EntityType entityType, int amount);

    void onStackedEntityDeath(Entity entity, Entity attacker, int amount, int maximumExperience);
}
