package com.massivecraft.factions.modules.missions.listeners;

import com.massivecraft.factions.modules.missions.MissionProgress;
import com.massivecraft.factions.modules.missions.MissionType;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;

public class MissionBukkitListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlacement(BlockPlaceEvent event) {
        if (event.isCancelled() || !event.canBuild()) return;
        contributeBlock(event.getPlayer(), event.getBlock(), MissionType.BLOCK_PLACE);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (event.isCancelled()) return;
        contributeBlock(event.getPlayer(), event.getBlock(), MissionType.BLOCK_BREAK);
    }

    private void contributeBlock(Player player, Block block, MissionType type) {
        MissionProgress.contribute(player, type, 1, mission -> mission.getItemStack() != null
                && mission.getItemStack().isSimilar(new ItemStack(block.getType())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFishEvent(PlayerFishEvent event) {
        if (event.isCancelled() || event.getCaught() == null) return;
        MissionProgress.contribute(event.getPlayer(), MissionType.FISH, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityKill(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        if (!(entity.getLastDamageCause() instanceof EntityDamageByEntityEvent)) return;
        EntityDamageByEntityEvent damage = (EntityDamageByEntityEvent) entity.getLastDamageCause();
        if (damage.isCancelled() || damage.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || !(damage.getDamager() instanceof Player)) return;

        MissionProgress.contribute((Player) damage.getDamager(), MissionType.ENTITY_KILL, 1,
                mission -> mission.getEntityType() == entity.getType());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onExpGain(PlayerExpChangeEvent event) {
        MissionProgress.contribute(event.getPlayer(), MissionType.EXP_GAINED, event.getAmount());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.isCancelled() || event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;
        MissionProgress.contribute(event.getPlayer(), MissionType.PEARL_USE, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamageDealt(EntityDamageByEntityEvent event) {
        if (event.isCancelled() || !(event.getDamager() instanceof Player)) return;
        MissionProgress.contribute((Player) event.getDamager(), MissionType.DAMAGE_DEALT, (int) event.getDamage());
    }
}
