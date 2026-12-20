package com.massivecraft.factions.listeners;

import com.massivecraft.factions.*;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.integration.regions.RegionHook;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.objects.BlockCoordinates;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.structure.FactionSpawnerValue;
import com.massivecraft.factions.modules.records.FactionSpawnerAction;
import com.massivecraft.factions.util.SpawnerUtility;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.message.TL;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityChangeBlockEvent;

public class FactionsBlockListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawnerPlaced(BlockPlaceEvent event) {
        FPlayer member = spawnerPlacer(event);
        if (member != null) MemberActivity.record(member, ActivityMetric.SPAWNERS, 1);
    }

    public static FPlayer spawnerPlacer(BlockPlaceEvent event) {
        if (event.isCancelled() || !event.canBuild() || event.getBlock().getType() != XMaterial.SPAWNER.parseMaterial()) return null;
        FPlayer member = FPlayers.getInstance().getByPlayer(event.getPlayer());
        if (member == null || !member.hasFaction() || member.isAdminBypassing()) return null;
        return Board.getInstance().getFactionAt(new FLocation(event.getBlock().getLocation())) == member.getFaction()
                ? member : null;
    }

    public static boolean playerCanBuildDestroyBlock(Player player, Location location, String action, boolean justCheck) {

        if (Conf.playersWhoBypassAllProtection.contains(player.getName())) return true;

        FPlayer me = FPlayers.getInstance().getById(player.getUniqueId().toString());

        if (me.isAdminBypassing()) return true;

        FLocation loc = new FLocation(location);
        Faction otherFaction = Board.getInstance().getFactionAt(loc);
        Faction myFaction = me.getFaction();

        if (otherFaction.isWilderness()) {
            if (Conf.worldGuardBuildPriority && RegionHook.getInstance().canBuildInRegion(player, location)) return true;
            if (location.getWorld() != null) {
                if (!Conf.wildernessDenyBuild || Conf.worldsNoWildernessProtection.contains(location.getWorld().getName())) return true;
            }
            if (!justCheck) TL.ACTION_DENIED_WILDERNESS.send(me, new Refactor("<action>", action));
            return false;
        }

        if (otherFaction.isSafeZone()) {
            if (Conf.worldGuardBuildPriority && RegionHook.getInstance().canBuildInRegion(player, location)) return true;
            if (!Conf.safeZoneDenyBuild || Permission.MANAGE_SAFE_ZONE.has(player)) return true;
            if (!justCheck) TL.ACTION_DENIED_SAFEZONE.send(me, new Refactor("<action>", action));
            return false;
        }

        if (otherFaction.isWarZone()) {
            if (Conf.worldGuardBuildPriority && RegionHook.getInstance().canBuildInRegion(player, location)) return true;
            if (!Conf.warZoneDenyBuild || Permission.MANAGE_WAR_ZONE.has(player)) return true;
            if (!justCheck) TL.ACTION_DENIED_WARZONE.send(me, new Refactor("<action>", action));
            return false;
        }

        if (!otherFaction.getId().equals(myFaction.getId())) {
            boolean pain = !justCheck && otherFaction.getAccess(me, PermissableAction.BUILD) == Access.ALLOW;
            return CheckActionState(otherFaction, loc, me, PermissableAction.fromString(action), pain);
        }

        if (otherFaction.getId().equals(myFaction.getId())) {
            boolean pain = !justCheck && myFaction.getAccess(me, PermissableAction.BUILD) == Access.ALLOW;
            return CheckActionState(myFaction, loc, me, PermissableAction.fromString(action), pain);
        }

        return false;
    }

    private static boolean CheckPlayerAccess(Player player, FPlayer me, FLocation loc, Faction myFaction, Access access, PermissableAction action, boolean shouldHurt) {
        boolean landOwned = (myFaction.doesLocationHaveOwnersSet(loc) && !myFaction.getOwnerList(loc).isEmpty());
        if ((landOwned && myFaction.getOwnerListString(loc).contains(player.getName())) || (me.getRole() == Role.LEADER && me.getFactionId().equals(myFaction.getId())))
            return true;
        else {


            if (landOwned && !myFaction.getOwnerListString(loc).contains(player.getName())) {
                TL.ACTIONS_OWNEDTERRITORYDENY.send(me, new Refactor("<owners>", myFaction.getOwnerListString(loc)));
                if (shouldHurt) {
                    player.damage(Conf.actionDeniedPainAmount);
                    TL.ACTIONS_NOPERMISSIONPAIN.send(me, new Refactor("<faction>", Board.getInstance().getFactionAt(loc).getTag(myFaction)), new Refactor("<action>", action.getName()));
                }
                return false;
            }

            if (!landOwned && access == Access.DENY) { // If land is not owned but access is set to DENY anyway
                if (shouldHurt) {
                    player.damage(Conf.actionDeniedPainAmount);
                    if ((Board.getInstance().getFactionAt(loc).getTag(myFaction)) != null)
                        TL.ACTIONS_NOPERMISSIONPAIN.send(me, new Refactor("<faction>", Board.getInstance().getFactionAt(loc).getTag(myFaction)), new Refactor("<action>", action.getName()));
                }
                TL.ACTIONS_NOPERMISSION.send(me, new Refactor("<faction>", myFaction.getTag(me.getFaction())), new Refactor("<action>", action.getName()));
                return false;
            } else if (access == Access.ALLOW) return true;
        }
        TL.ACTIONS_NOPERMISSION.send(me, new Refactor("<faction>", myFaction.getTag(me.getFaction())), new Refactor("<action>", action.getName()));
        return false;
    }

    private static boolean CheckActionState(Faction target, FLocation location, FPlayer me, PermissableAction action, boolean pain) {
        if (Conf.ownedAreasEnabled && target.doesLocationHaveOwnersSet(location) && !target.playerHasOwnershipRights(me, location)) {
            // If pain should be applied
            if (pain && Conf.ownedAreaPainBuild)
                TL.ACTIONS_OWNEDTERRITORYPAINDENY.send(me, new Refactor("<faction>", target.getOwnerListString(location)), new Refactor("<action>", action.getName()));
            if (Conf.ownedAreaDenyBuild && pain) return false;
            else if (Conf.ownedAreaDenyBuild) {
                TL.ACTIONS_NOPERMISSION.send(me, new Refactor("<faction>", target.getTag(me.getFaction())), new Refactor("<action>", action.getName()));
                return false;
            }
        }
        return CheckPlayerAccess(me.getPlayer(), me, location, target, target.getAccess(me, action), action, pain);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {

        if (!event.canBuild()) return;
        if (event.getBlockPlaced().getType() == Material.FIRE) return;

        if (!playerCanBuildDestroyBlock(event.getPlayer(), event.getBlock().getLocation(), "build", false)) {
            event.setCancelled(true);
            return;
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockFromTo(BlockFromToEvent event) {
        if (!Conf.handleExploitLiquidFlow) return;
        if (event.getBlock().isLiquid()) {
            if (event.getToBlock().isEmpty()) {
                Faction from = Board.getInstance().getFactionAt(new FLocation(event.getBlock()));
                Faction to = Board.getInstance().getFactionAt(new FLocation(event.getToBlock()));
                if (from == to) return;
                // from faction != to faction
                if (to.isNormal()) {
                    if (from.isNormal() && from.getRelationTo(to).isAlly()) {
                        return;
                    }
                    event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockDamage(BlockDamageEvent event) {
        if (event.getInstaBreak() && !playerCanBuildDestroyBlock(event.getPlayer(), event.getBlock().getLocation(), "destroy", false))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockPistonExtend(BlockPistonExtendEvent event) {
        if (!Conf.pistonProtectionThroughDenyBuild) return;
        Faction pistonFaction = Board.getInstance().getFactionAt(new FLocation(event.getBlock()));

        // target end-of-the-line empty (air) block which is being pushed into, including if piston itself would extend into air
        Block targetBlock = event.getBlock().getRelative(event.getDirection(), event.getLength() + 1);

        // if potentially pushing into air/water/lava in another territory, we need to check it out
        if ((targetBlock.isEmpty() || targetBlock.isLiquid()) && !canPistonMoveBlock(pistonFaction, targetBlock.getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockPistonRetract(BlockPistonRetractEvent event) {
        // if not a sticky piston, retraction should be fine
        if (!event.isSticky() || !Conf.pistonProtectionThroughDenyBuild) {
            return;
        }

        /*Location targetLoc = event.getRetractLocation();*/
        Location targetLoc = event.getBlock().getRelative(event.getDirection().getOppositeFace(), 2).getLocation();
        Faction otherFaction = Board.getInstance().getFactionAt(new FLocation(targetLoc));

        // Check if the piston is moving in a faction's territory. This disables pistons entirely in faction territory.
        if (otherFaction.isNormal() && AtlasConfig.getInstance().getFaction().isPistonDisabledInTerritory()) {
            event.setCancelled(true);
            return;
        }

        // if potentially retracted block is just air/water/lava, no worries
        if (targetLoc.getBlock().isEmpty() || targetLoc.getBlock().isLiquid()) return;
        Faction pistonFaction = Board.getInstance().getFactionAt(new FLocation(event.getBlock()));
        if (!canPistonMoveBlock(pistonFaction, targetLoc)) event.setCancelled(true);

    }

    private boolean canPistonMoveBlock(Faction pistonFaction, Location target) {
        Faction otherFaction = Board.getInstance().getFactionAt(new FLocation(target));

        if (pistonFaction == otherFaction) return true;

        if (otherFaction.isWilderness()) return !Conf.wildernessDenyBuild || Conf.worldsNoWildernessProtection.contains(target.getWorld().getName());
        else if (otherFaction.isSafeZone()) return !Conf.safeZoneDenyBuild;
        else if (otherFaction.isWarZone()) return !Conf.warZoneDenyBuild;

        Relation rel = pistonFaction.getRelationTo(otherFaction);
        return !rel.confDenyBuild(otherFaction.hasPlayersOnline());
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {

        if (!playerCanBuildDestroyBlock(event.getPlayer(), event.getBlock().getLocation(), "destroy", false)) {
            event.setCancelled(true);
            return;
        }

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(event.getPlayer());
        if (fPlayer == null || !fPlayer.hasFaction()) return;
        Faction faction = fPlayer.getFaction();

        if (event.getBlock().getType() == XMaterial.SPAWNER.parseMaterial()) {

            if (fPlayer.isAdminBypassing()) return;
            Access access = fPlayer.getFaction().getAccess(fPlayer, PermissableAction.SPAWNER_MINE);

            if (access == Access.DENY) {
                TL.GENERIC_FPERM_NOPERMISSION.send(fPlayer, new Refactor("<action>", "mine spawners"));
                event.setCancelled(true);
                return;
            }

            Block block = event.getBlock();
            CreatureSpawner cs = (CreatureSpawner) block.getState();
            EntityType spawnerType = cs.getSpawnedType();

            FactionValue factionValue = ValueData.get(faction.getId());

            if (factionValue != null) {
                factionValue.removeSpawnerValue(new BlockCoordinates(block.getX(), block.getY(), block.getZ(), block.getWorld().getName()));
            }

            Records.getInstance().addRecord(faction, FactionAction.SPAWNER, new FactionSpawnerAction(event.getPlayer(), false, block.getLocation(), spawnerType));

            for (FPlayer player : faction.getFPlayersWhereOnline(true)) {

                if (!AtlasConfig.getInstance().getFaction().isSpawnerMonitorCommand()
                        || !player.getSetting(SettingsMenu.FactionSettings.SPAWNER_MONITOR)) continue;

                TL.GENERIC_SPAWNER_NOTIFICATION.send(player,
                        new Refactor("<player>", fPlayer.getName()),
                        new Refactor("<action>", "broke"),
                        new Refactor("<type>", SpawnerUtility.getSpawner(spawnerType, 1).getItemMeta().getDisplayName()),
                        new Refactor("<x>", block.getX()),
                        new Refactor("<y>", block.getY()),
                        new Refactor("<z>", block.getZ()));
            }
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onBlockPlace2(BlockPlaceEvent event) {

        if (!playerCanBuildDestroyBlock(event.getPlayer(), event.getBlock().getLocation(), "build", false)) {
            event.setCancelled(true);
            return;
        }

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(event.getPlayer());

        if (fPlayer == null || !fPlayer.hasFaction()) return;

        if (event.getBlock().getType() == XMaterial.SPAWNER.parseMaterial()) {

            if (fPlayer.isAdminBypassing()) return;

            Access access = fPlayer.getFaction().getAccess(fPlayer, PermissableAction.SPAWNER_BUILD);

            if (access == Access.DENY) {
                TL.GENERIC_FPERM_NOPERMISSION.send(fPlayer, new Refactor("<action>", "mine spawners"));
                event.setCancelled(true);
                return;
            }

            Faction faction = fPlayer.getFaction();
            Block block = event.getBlock();

            CreatureSpawner spawner = (CreatureSpawner) block.getState();
            EntityType entityType = spawner.getSpawnedType();

            FactionValue factionValue = ValueData.get(faction.getId());
            if (factionValue == null) return;

            BlockCoordinates blockCoordinates = new BlockCoordinates(block.getX(), block.getY(), block.getZ(), block.getWorld().getName());
            factionValue.putSpawnerValue(blockCoordinates, new FactionSpawnerValue(entityType, 1));

            Records.getInstance().addRecord(faction, FactionAction.SPAWNER, new FactionSpawnerAction(event.getPlayer(), true, block.getLocation(), entityType));

            for (FPlayer player : faction.getFPlayersWhereOnline(true)) {

                if (!AtlasConfig.getInstance().getFaction().isSpawnerMonitorCommand()
                        || !player.getSetting(SettingsMenu.FactionSettings.SPAWNER_MONITOR)) continue;

                TL.GENERIC_SPAWNER_NOTIFICATION.send(player,
                        new Refactor("<player>", fPlayer.getName()),
                        new Refactor("<action>", "placed"),
                        new Refactor("<type>", SpawnerUtility.getSpawner(entityType, 1).getItemMeta().getDisplayName()),
                        new Refactor("<x>", block.getX()),
                        new Refactor("<y>", block.getY()),
                        new Refactor("<z>", block.getZ()));
            }
        }
    }

    @EventHandler
    public void onFarmLandDamage(EntityChangeBlockEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            if (!playerCanBuildDestroyBlock(player, event.getBlock().getLocation(), PermissableAction.DESTROY.name(), true)) {
                FPlayer me = FPlayers.getInstance().getByPlayer(player);
                Faction otherFaction = Board.getInstance().getFactionAt(new FLocation(event.getBlock().getLocation()));
                TL.ACTION_DENIED_OTHER.send(me, new Refactor("<faction>", otherFaction.getTag()), new Refactor("<action>", "trample crops"));
                event.setCancelled(true);
            }
        }
    }
}
