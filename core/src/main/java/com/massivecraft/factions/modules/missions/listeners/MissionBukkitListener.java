package com.massivecraft.factions.modules.missions.listeners;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.modules.missions.Mission;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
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

    /*
     * TODO
     *  AMOUNT SOLD
     *  FACTIONS RAIDED
     *  KOTH CAPTURE
     *  DISTANCE TRAVEL
     */

    @EventHandler
    public void onBlockPlacement(BlockPlaceEvent event) {

        Player player = event.getPlayer();
        Block block = event.getBlock();

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = fPlayer.getFaction();

        if (faction.getMissionType() == null || faction.getMissionType() != MissionType.BLOCK_PLACE) return;

        Mission mission = faction.getMissionStatus();

        if (!mission.getItemStack().isSimilar(new ItemStack(block.getType(), 1, (byte) block.getType().getMaxDurability()))) return;

        mission.increment(1);

        if (mission.getCurrentStatus() >= mission.getRequiredAmount()) {

            TL.COMMAND_MISSION_FINISH.send(faction);

            for (String commands : mission.getCommands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), AdvancedMessage.plain(commands, new Refactor("<faction>", faction.getTag()), new Refactor("<player>", player.getName())));
            }

            faction.setMissionStatus(null);
            faction.setMissionType(null);
        }

        AdvancedMessage.actionBar(player, TL.COMMAND_MISSION_CONTRIBUTE.toString(new Refactor("<status>", mission.getCurrentStatus()), new Refactor("<required>", mission.getRequiredAmount())));
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = fPlayer.getFaction();

        if (faction.getMissionType() == null || faction.getMissionType() != MissionType.BLOCK_BREAK) return;

        Mission mission = faction.getMissionStatus();

        if (!mission.getItemStack().isSimilar(new ItemStack(block.getType(), 1, (byte) block.getType().getMaxDurability()))) return;

        mission.increment(1);

        if (mission.getCurrentStatus() >= mission.getRequiredAmount()) {

            TL.COMMAND_MISSION_FINISH.send(faction);

            for (String commands : mission.getCommands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), AdvancedMessage.plain(commands, new Refactor("<faction>", faction.getTag()), new Refactor("<player>", player.getName())));
            }

            faction.setMissionStatus(null);
            faction.setMissionType(null);
        }

        AdvancedMessage.actionBar(player, TL.COMMAND_MISSION_CONTRIBUTE.toString(new Refactor("<status>", mission.getCurrentStatus()), new Refactor("<required>", mission.getRequiredAmount())));
    }

    @EventHandler
    public void onFishEvent(PlayerFishEvent event) {

        if (event.isCancelled()) return;

        Player player = event.getPlayer();
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = fPlayer.getFaction();

        if (event.getCaught() == null) return;

        if (faction.getMissionType() == null || faction.getMissionType() != MissionType.FISH) return;

        Mission mission = faction.getMissionStatus();

        mission.increment(1);

        if (mission.getCurrentStatus() >= mission.getRequiredAmount()) {

            TL.COMMAND_MISSION_FINISH.send(faction);

            for (String commands : mission.getCommands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), AdvancedMessage.plain(commands, new Refactor("<faction>", faction.getTag()), new Refactor("<player>", player.getName())));
            }

            faction.setMissionStatus(null);
            faction.setMissionType(null);
        }

        AdvancedMessage.actionBar(player, TL.COMMAND_MISSION_CONTRIBUTE.toString(new Refactor("<status>", mission.getCurrentStatus()), new Refactor("<required>", mission.getRequiredAmount())));
    }

    @EventHandler
    public void onEntityKill(EntityDeathEvent event) {

        Entity entity = event.getEntity();

        if (!(entity.getLastDamageCause() instanceof EntityDamageByEntityEvent)) return;

        EntityDamageByEntityEvent entityDamageEvent = (EntityDamageByEntityEvent) entity.getLastDamageCause();

        if (entityDamageEvent.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;

        Entity attacker = entityDamageEvent.getDamager();

        if (!(attacker instanceof Player)) return;

        Player player = ((Player) attacker).getPlayer();
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = fPlayer.getFaction();

        if (faction.getMissionType() == null || faction.getMissionType() != MissionType.ENTITY_KILL) return;

        Mission mission = faction.getMissionStatus();

        if (mission.getEntityType() != entity.getType()) return;

        mission.increment(1);

        if (mission.getCurrentStatus() >= mission.getRequiredAmount()) {

            TL.COMMAND_MISSION_FINISH.send(faction);

            for (String commands : mission.getCommands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), AdvancedMessage.plain(commands, new Refactor("<faction>", faction.getTag()), new Refactor("<player>", player.getName())));
            }

            faction.setMissionStatus(null);
            faction.setMissionType(null);
        }

        AdvancedMessage.actionBar(player, TL.COMMAND_MISSION_CONTRIBUTE.toString(new Refactor("<status>", mission.getCurrentStatus()), new Refactor("<required>", mission.getRequiredAmount())));
    }

    @EventHandler
    public void onExpGain(PlayerExpChangeEvent event) {

        if (event.getAmount() <= 0) return;

        Player player = event.getPlayer();
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = fPlayer.getFaction();

        if (faction.getMissionType() == null || faction.getMissionType() != MissionType.EXP_GAINED) return;

        Mission mission = faction.getMissionStatus();

        mission.increment(event.getAmount());

        if (mission.getCurrentStatus() >= mission.getRequiredAmount()) {

            TL.COMMAND_MISSION_FINISH.send(faction);

            for (String commands : mission.getCommands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), AdvancedMessage.plain(commands, new Refactor("<faction>", faction.getTag()), new Refactor("<player>", player.getName())));
            }

            faction.setMissionStatus(null);
            faction.setMissionType(null);
        }

        AdvancedMessage.actionBar(player, TL.COMMAND_MISSION_CONTRIBUTE.toString(new Refactor("<status>", mission.getCurrentStatus()), new Refactor("<required>", mission.getRequiredAmount())));
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {

        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;

        Player player = event.getPlayer();
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = fPlayer.getFaction();

        if (faction.getMissionType() == null || faction.getMissionType() != MissionType.PEARL_USE) return;

        Mission mission = faction.getMissionStatus();

        mission.increment(1);

        if (mission.getCurrentStatus() >= mission.getRequiredAmount()) {

            TL.COMMAND_MISSION_FINISH.send(faction);

            for (String commands : mission.getCommands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), AdvancedMessage.plain(commands, new Refactor("<faction>", faction.getTag()), new Refactor("<player>", player.getName())));
            }

            faction.setMissionStatus(null);
            faction.setMissionType(null);
        }

        AdvancedMessage.actionBar(player, TL.COMMAND_MISSION_CONTRIBUTE.toString(new Refactor("<status>", mission.getCurrentStatus()), new Refactor("<required>", mission.getRequiredAmount())));
    }

    @EventHandler
    public void onDamageDealt(EntityDamageByEntityEvent event) {

        if (event.isCancelled()) return;

        Entity entity = event.getEntity();
        Entity attacker = event.getDamager();

        if (!(attacker instanceof Player)) return;

        Player player = ((Player) attacker).getPlayer();
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = fPlayer.getFaction();

        if (faction.getMissionType() == null || faction.getMissionType() != MissionType.DAMAGE_DEALT) return;

        Mission mission = faction.getMissionStatus();

        mission.increment((int) event.getDamage());

        if (mission.getCurrentStatus() >= mission.getRequiredAmount()) {

            TL.COMMAND_MISSION_FINISH.send(faction);

            for (String commands : mission.getCommands()) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), AdvancedMessage.plain(commands, new Refactor("<faction>", faction.getTag()), new Refactor("<player>", player.getName())));
            }

            faction.setMissionStatus(null);
            faction.setMissionType(null);
        }

        AdvancedMessage.actionBar(player, TL.COMMAND_MISSION_CONTRIBUTE.toString(new Refactor("<status>", mission.getCurrentStatus()), new Refactor("<required>", mission.getRequiredAmount())));
    }

}
