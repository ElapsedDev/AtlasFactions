package com.massivecraft.factions.modules.missions.listeners;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.listeners.FactionsBlockListener;
import com.massivecraft.factions.modules.missions.MissionProgress;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.modules.progression.Progression;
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
        ProgressSource source = Progression.tracks(ProgressSource.SPAWNERS)
                && FactionsBlockListener.spawnerPlacer(event) != null ? ProgressSource.SPAWNERS : null;
        contributeBlock(event.getPlayer(), event.getBlock(), MissionType.BLOCK_PLACE, source);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (event.isCancelled()) return;
        contributeBlock(event.getPlayer(), event.getBlock(), MissionType.BLOCK_BREAK, null);
    }

    private void contributeBlock(Player player, Block block, MissionType type, ProgressSource source) {
        MissionProgress.contribute(player, type, 1, mission -> mission.getItemStack() != null
                && mission.getItemStack().isSimilar(new ItemStack(block.getType())), source, null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFishEvent(PlayerFishEvent event) {
        if (event.isCancelled() || event.getCaught() == null) return;
        ProgressSource source = event.getState() == PlayerFishEvent.State.CAUGHT_FISH ? ProgressSource.FISH : null;
        MissionProgress.contribute(event.getPlayer(), MissionType.FISH, 1, mission -> true, source, null);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityKill(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        Player attacker = directAttacker(entity);
        FPlayer victim = entity instanceof Player ? missionVictim((Player) entity, attacker) : null;
        if (attacker == null) return;
        ProgressSource source = victim == null ? null : ProgressSource.ENEMY_KILLS;
        MissionProgress.contribute(attacker, MissionType.ENTITY_KILL, 1,
                mission -> mission.getEntityType() == entity.getType(), source, victim);
    }

    private FPlayer missionVictim(Player victim, Player attacker) {
        if (!Progression.tracks(ProgressSource.ENEMY_KILLS)) return null;
        Player killer = victim.getKiller();
        if (killer == null || killer.getUniqueId().equals(victim.getUniqueId())) return null;
        FPlayer defeated = FPlayers.getInstance().getByPlayer(victim);
        if (attacker != null && killer.getUniqueId().equals(attacker.getUniqueId())) return defeated;
        // Indirect kills still count for progression. Missions require a direct hit.
        Progression.enemyKill(FPlayers.getInstance().getByPlayer(killer), defeated);
        return null;
    }

    private Player directAttacker(Entity entity) {
        if (!(entity.getLastDamageCause() instanceof EntityDamageByEntityEvent)) return null;
        EntityDamageByEntityEvent damage = (EntityDamageByEntityEvent) entity.getLastDamageCause();
        if (damage.isCancelled() || damage.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || !(damage.getDamager() instanceof Player)) return null;
        return (Player) damage.getDamager();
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
