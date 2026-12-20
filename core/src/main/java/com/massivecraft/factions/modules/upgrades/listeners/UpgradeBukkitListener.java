package com.massivecraft.factions.modules.upgrades.listeners;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.util.MathUtility;
import com.massivecraft.factions.modules.upgrades.FactionUpgrade;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;

import java.util.EnumSet;
import java.util.Set;

public class UpgradeBukkitListener implements Listener {

    protected Set<Material> CROPS;

    public UpgradeBukkitListener() {
        this.CROPS = EnumSet.noneOf(Material.class);

        this.CROPS.add(Material.SUGAR_CANE);
        this.CROPS.add(Material.WHEAT);
        this.CROPS.add(Material.PUMPKIN);
    }

    @EventHandler
    public void onBlockGrowth(BlockGrowEvent event) {
        if (!AtlasConfig.getInstance().getUpgrade().isEnabled()) return;

        Block block = event.getBlock();

        if (!this.CROPS.contains(block.getType())) return;

        Faction faction = Board.getInstance().getFactionAt(new FLocation(block.getLocation()));

        FactionUpgrade upgrade = faction.getUpgrade(UpgradeType.CROPS);

        if (!MathUtility.getRandPercent(upgrade.getChance())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onExpDrop(EntityDeathEvent event) {
        if (!AtlasConfig.getInstance().getUpgrade().isEnabled()) return;

        Entity entity =  event.getEntity();

        if (!(entity instanceof Player)) return;

        Faction faction = Board.getInstance().getFactionAt(new FLocation(entity.getLocation()));

        FactionUpgrade upgrade = faction.getUpgrade(UpgradeType.EXP);

        if (!MathUtility.getRandPercent(upgrade.getChance())) return;

        int exp = event.getDroppedExp();
        int multiplier = (int) upgrade.getMultiplier();

        event.setDroppedExp(exp * multiplier);
    }

    @EventHandler
    public void onWaterRedstone(BlockFromToEvent event) {
        if (!AtlasConfig.getInstance().getUpgrade().isEnabled()) return;

        Block block = event.getToBlock();

        if (block.getType() != Material.REDSTONE) return;

        Faction faction = Board.getInstance().getFactionAt(new FLocation(block.getLocation()));

        if (faction.getUpgrade(UpgradeType.WATERPROOF_REDSTONE) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCreatureSpawnEvent(SpawnerSpawnEvent event) {
        if (!AtlasConfig.getInstance().getUpgrade().isEnabled()) return;

        if (event.isCancelled()) return;

        if (event.getSpawner() == null || event.getSpawner().getBlock() == null) return;

        CreatureSpawner creatureSpawner = event.getSpawner();
        EntityType entity = event.getEntityType();

        Faction faction = Board.getInstance().getFactionAt(new FLocation(event.getLocation()));

        FactionUpgrade upgrade = faction.getUpgrade(UpgradeType.SPAWNER);

        if (!MathUtility.getRandPercent(upgrade.getChance())) {
            return;
        }

        creatureSpawner.setDelay((int) (creatureSpawner.getDelay() / upgrade.getMultiplier()));
    }

}
