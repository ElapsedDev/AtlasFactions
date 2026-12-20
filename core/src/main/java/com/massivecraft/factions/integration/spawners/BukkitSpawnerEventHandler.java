package com.massivecraft.factions.integration.spawners;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.modules.missions.MissionProgress;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.upgrades.FactionUpgrade;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.objects.BlockCoordinates;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.util.MathUtility;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class BukkitSpawnerEventHandler implements SpawnerEventHandler {

    private static final int MAX_DROPS_PER_TICK = 32;

    @Override
    public int adjustEntityStackAmount(Entity entity, int amount) {
        if (entity == null || amount < 1) return Math.max(1, amount);
        if (!AtlasConfig.getInstance().getUpgrade().isEnabled()) return amount;

        Faction faction = Board.getInstance().getFactionAt(new FLocation(entity.getLocation()));
        if (faction == null) return amount;

        FactionUpgrade upgrade = faction.getUpgrade(UpgradeType.SPAWNER);
        if (upgrade == null || !MathUtility.getRandPercent(upgrade.getChance())) return amount;

        double adjusted = amount * upgrade.getMultiplier();
        if (!Double.isFinite(adjusted) || adjusted < 1.0D) return amount;
        if (adjusted >= Integer.MAX_VALUE) return Integer.MAX_VALUE;

        return (int) adjusted;
    }

    @Override
    public void onSpawnerStack(Block block, EntityType entityType, int amount) {
        if (block == null || entityType == null || amount < 1 || block.getWorld() == null) return;

        Faction faction = Board.getInstance().getFactionAt(new FLocation(block));
        if (faction == null) return;

        FactionValue factionValue = ValueData.get(faction.getId());
        if (factionValue == null) return;

        BlockCoordinates coordinates = new BlockCoordinates(
                block.getX(),
                block.getY(),
                block.getZ(),
                block.getWorld().getName()
        );
        factionValue.addSpawnerValue(coordinates, entityType, amount);
    }

    @Override
    public void onStackedEntityDeath(
            Entity entity,
            Entity attacker,
            int amount,
            int maximumExperience
    ) {
        if (entity == null || amount < 1) return;

        handleCreeperTnt(entity, amount);
        handleMission(entity, attacker, maximumExperience);
    }

    private void handleCreeperTnt(Entity entity, int amount) {
        if (entity.getType() != EntityType.CREEPER) return;

        Location location = entity.getLocation();
        Faction faction = Board.getInstance().getFactionAt(new FLocation(location));
        if (faction == null) return;

        if (faction.isWilderness() || !AtlasConfig.getInstance().getFaction().isTntVaultCommand()) {
            dropTnt(location, amount);
            return;
        }

        int deposited;
        synchronized (faction) {
            FactionUpgrade upgrade = faction.getUpgrade(UpgradeType.TNT_STORAGE);
            int capacity = upgrade == null ? 0 : Math.max(0, upgrade.getExpansion());
            long available = Math.max(0L, capacity - Math.max(0L, faction.getTNT()));
            deposited = (int) Math.min(amount, available);
            if (deposited > 0) faction.depositTNT(deposited);
        }
        dropTnt(location, amount - deposited);
    }

    private void dropTnt(Location location, int amount) {
        World world = location.getWorld();
        if (amount < 1 || world == null) return;

        int stackSize = Material.TNT.getMaxStackSize();
        for (int i = 0; i < MAX_DROPS_PER_TICK && amount > 0; i++) {
            int batch = Math.min(stackSize, amount);
            world.dropItem(location, new ItemStack(Material.TNT, batch));
            amount -= batch;
        }
        if (amount > 0) {
            // Large mob stacks must not spawn every item entity in a single death event.
            int remaining = amount;
            FactionsPlugin.getInstance().getTaskScheduler().runAtLocationDelayed(
                    "creeper-tnt-drops", location, 1L, () -> dropTnt(location, remaining));
        }
    }

    private void handleMission(Entity entity, Entity attacker, int maximumExperience) {
        if (!(attacker instanceof Player)) return;

        Player player = (Player) attacker;
        if (maximumExperience > 0) {
            int experience = maximumExperience == Integer.MAX_VALUE ? Integer.MAX_VALUE : 1 + maximumExperience;
            if (MissionProgress.contribute(player, MissionType.EXP_GAINED, experience)) return;
        }
        MissionProgress.contribute(player, MissionType.ENTITY_KILL, 1,
                mission -> mission.getEntityType() == entity.getType());
    }
}
