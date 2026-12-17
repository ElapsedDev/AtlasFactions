package com.massivecraft.factions.listeners;

import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.*;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.databases.Cache;
import com.massivecraft.factions.modules.records.FactionAction;
import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.modules.records.FactionChestAction;
import com.massivecraft.factions.util.*;
import com.massivecraft.factions.event.FPlayerBlockCancelEvent;
import com.massivecraft.factions.event.FactionDisbandEvent;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.tasks.FlyParticles;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryHook;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryEntry;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.logging.Level;

public class FactionsPlayerListener implements Listener {

    public FactionsPlayerListener() {
        for (Player player : FactionsPlugin.getInstance().getServer().getOnlinePlayers()) initPlayer(player);
    }

    public static boolean playerCanUseItemHere(Player player, Location location, Material material, boolean justCheck, PermissableAction permissableAction) {

        if (Conf.playersWhoBypassAllProtection.contains(player.getName())) return true;

        FPlayer me = FPlayers.getInstance().getByPlayer(player);
        if (me.isAdminBypassing()) return true;

        FLocation loc = new FLocation(location);
        Faction otherFaction = Board.getInstance().getFactionAt(loc);

        if (me.getFaction().getId().equalsIgnoreCase(otherFaction.getId())) return true;

        if (AtlasConfig.getInstance().getFaction().isHcfEnabled() && otherFaction.getLandRounded() > otherFaction.getPowerRounded()) return true;

        if (otherFaction.isWilderness()) {
            if (!Conf.wildernessDenyUseage || Conf.worldsNoWildernessProtection.contains(location.getWorld().getName())) return true;
            if (!justCheck) TL.PLAYER_USE_WILDERNESS.send(me, new Refactor("<material>", TextUtil.getMaterialName(material)));
            return false;
        } else if (otherFaction.isSafeZone()) {
            if (!Conf.safeZoneDenyUseage || Permission.MANAGE_SAFE_ZONE.has(player)) return true;
            if (!justCheck) TL.PLAYER_USE_SAFEZONE.send(me, new Refactor("<material>", TextUtil.getMaterialName(material)));
            return false;
        } else if (otherFaction.isWarZone()) {
            if (!Conf.warZoneDenyUseage || Permission.MANAGE_WAR_ZONE.has(player)) return true;
            if (!justCheck) TL.PLAYER_USE_WARZONE.send(me, new Refactor("<material>", TextUtil.getMaterialName(material)));
            return false;
        }

        // We should only after knowing it's not wilderness, otherwise gets bypassed
        if (otherFaction.hasPlayersOnline()) {
            // This should be inverted to prevent bypasing
            if (Conf.territoryDenyUseageMaterials.contains(material)) return false; // Item should not be used, deny.
        } else {
            if (Conf.territoryDenyUseageMaterialsWhenOffline.contains(material))
                return false; // Item should not be used, deny.
        }

        Access access = otherFaction.getAccess(me, permissableAction);
        return checkPlayerAccess(player, me, loc, otherFaction, access, permissableAction, false);
    }

    public static boolean canPlayerUseBlock(Player player, Block block, boolean justCheck) {

        if (Conf.playersWhoBypassAllProtection.contains(player.getName())) return true;

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        if (fPlayer.isAdminBypassing()) return true;

        FLocation fLocation = new FLocation(block);
        Faction otherFaction = Board.getInstance().getFactionAt(fLocation);
        Faction myFaction = fPlayer.getFaction();

        if (otherFaction.isSystemFaction()) return true;

        if (myFaction.isWilderness()) {
            TL.GENERTIC_ACTION_NOPERMISSION.send(fPlayer, new Refactor("<action>", block.getType().toString().replace("_", " ")));
            return false;
        }

        if (AtlasConfig.getInstance().getFaction().isHcfEnabled() && otherFaction.getLandRounded() > otherFaction.getPowerRounded()) return true;

        if (otherFaction.getId().equals(myFaction.getId()) && fPlayer.getRole() == Role.LEADER) return true;
        PermissableAction action = GetPermissionFromUsableBlock(block);
        if (action == null) return false;
        if (!otherFaction.getId().equals(myFaction.getId())) {
            boolean pain = !justCheck && otherFaction.getAccess(fPlayer, PermissableAction.BUILD) == Access.ALLOW;
            return checkPlayerAccess(player, fPlayer, fLocation, otherFaction, otherFaction.getAccess(fPlayer, action), action, pain);
        } else if (otherFaction.getId().equals(myFaction.getId())) {
            return checkPlayerAccess(player, fPlayer, fLocation, myFaction, myFaction.getAccess(fPlayer, action), action, (!justCheck && myFaction.getAccess(fPlayer, PermissableAction.BUILD) == Access.ALLOW));
        }
        return checkPlayerAccess(player, fPlayer, fLocation, myFaction, otherFaction.getAccess(fPlayer, action), action, Conf.territoryPainBuild);
    }

    public static boolean preventCommand(String fullCmd, Player player) {

        if ((Conf.territoryNeutralDenyCommands.isEmpty() && Conf.territoryEnemyDenyCommands.isEmpty() && Conf.permanentFactionMemberDenyCommands.isEmpty() && Conf.warzoneDenyCommands.isEmpty())) return false;

        fullCmd = fullCmd.toLowerCase();

        FPlayer me = FPlayers.getInstance().getByPlayer(player);

        String shortCmd;  // command without the slash at the beginning
        if (fullCmd.startsWith("/")) {
            shortCmd = fullCmd.substring(1);
        } else {
            shortCmd = fullCmd;
            fullCmd = "/" + fullCmd;
        }

        if (me.hasFaction() && !me.isAdminBypassing() && !Conf.permanentFactionMemberDenyCommands.isEmpty() && me.getFaction().isPermanent() && isCommandInList(fullCmd, shortCmd, Conf.permanentFactionMemberDenyCommands.iterator())) {
            TL.PLAYER_COMMAND_PERMANENT.send(me, new Refactor("<command>", fullCmd));
            return true;
        }

        Faction at = Board.getInstance().getFactionAt(new FLocation(player.getLocation()));
        if (at.isWilderness() && !Conf.wildernessDenyCommands.isEmpty() && !me.isAdminBypassing() && isCommandInList(fullCmd, shortCmd, Conf.wildernessDenyCommands.iterator())) {
            TL.PLAYER_COMMAND_WILDERNESS.send(me, new Refactor("<command>", fullCmd));
            return true;
        }

        Relation rel = at.getRelationTo(me);
        if (at.isNormal() && rel.isAlly() && !Conf.territoryAllyDenyCommands.isEmpty() && !me.isAdminBypassing() && isCommandInList(fullCmd, shortCmd, Conf.territoryAllyDenyCommands.iterator())) {
            TL.PLAYER_COMMAND_ALLY.send(me, new Refactor("<command>", fullCmd));
            return true;
        }

        if (at.isNormal() && rel.isNeutral() && !Conf.territoryNeutralDenyCommands.isEmpty() && !me.isAdminBypassing() && isCommandInList(fullCmd, shortCmd, Conf.territoryNeutralDenyCommands.iterator())) {
            TL.PLAYER_COMMAND_NEUTRAL.send(me, new Refactor("<command>", fullCmd));
            return true;
        }

        if (at.isNormal() && rel.isEnemy() && !Conf.territoryEnemyDenyCommands.isEmpty() && !me.isAdminBypassing() && isCommandInList(fullCmd, shortCmd, Conf.territoryEnemyDenyCommands.iterator())) {
            TL.PLAYER_COMMAND_ENEMY.send(me, new Refactor("<command>", fullCmd));
            return true;
        }

        if (at.isWarZone() && !Conf.warzoneDenyCommands.isEmpty() && !me.isAdminBypassing() && isCommandInList(fullCmd, shortCmd, Conf.warzoneDenyCommands.iterator())) {
            TL.PLAYER_COMMAND_WARZONE.send(me, new Refactor("<command>", fullCmd));
            return true;
        }

        return false;
    }

    private static boolean isCommandInList(String fullCmd, String shortCmd, Iterator<String> iter) {
        String cmdCheck;
        while (iter.hasNext()) {

            cmdCheck = iter.next();

            if (cmdCheck == null) {
                iter.remove();
                continue;
            }

            cmdCheck = cmdCheck.toLowerCase();
            if (fullCmd.startsWith(cmdCheck) || shortCmd.startsWith(cmdCheck)) return true;
        }
        return false;
    }

    private static boolean checkPlayerAccess(Player player, FPlayer me, FLocation loc, Faction factionToCheck, Access access, PermissableAction action, boolean pain) {
        boolean doPain = pain || Conf.handleExploitInteractionSpam;
        if (access != null) {
            boolean landOwned = (factionToCheck.doesLocationHaveOwnersSet(loc) && !factionToCheck.getOwnerList(loc).isEmpty());
            if ((landOwned && factionToCheck.getOwnerListString(loc).contains(player.getName())) || (me.getRole() == Role.LEADER && me.getFactionId().equals(factionToCheck.getId()))) {
                return true;
            } else if (landOwned && !factionToCheck.getOwnerListString(loc).contains(player.getName())) {
                TL.ACTIONS_OWNEDTERRITORYDENY.send(me, new Refactor("<owners>", factionToCheck.getOwnerListString(loc)));
                if (doPain) player.damage(Conf.actionDeniedPainAmount);
                return false;
            } else if (!landOwned && access == Access.ALLOW) {
                return true;
            } else {
                TL.PLAYER_USE_TERRITORY.send(me, new Refactor("<action>", action.getName()), new Refactor("<faction>", factionToCheck.getTag(me.getFaction())));
                return false;
            }
        }

        if (me.getRole().equals(Role.LEADER) && me.getFaction().equals(factionToCheck)) return true;
        if (factionToCheck != null) TL.PLAYER_USE_TERRITORY.send(me, new Refactor("<action>", action.getName()), new Refactor("<faction>", factionToCheck.getTag(me.getFaction())));
        return false;
    }

    private static PermissableAction GetPermissionFromUsableBlock(Block block) {
        return GetPermissionFromUsableBlock(block.getType());
    }

    private static PermissableAction GetPermissionFromUsableBlock(Material material) {
        // Check for doors that might have diff material name in old version.
        if (material.name().contains("DOOR") || material.name().contains("FENCE_GATE"))
            return PermissableAction.DOOR;
        if (material.name().toUpperCase().contains("BUTTON") || material.name().toUpperCase().contains("PRESSURE") || material.name().contains("DIODE") || material.name().contains("COMPARATOR"))
            return PermissableAction.BUTTON;

        Material ENCHANTMENT_TABLE = XMaterial.ENCHANTING_TABLE.parseMaterial();

        if (material == ENCHANTMENT_TABLE) return PermissableAction.CONTAINER;

        switch (material) {
            case LEVER:
                return PermissableAction.LEVER;
            case DARK_OAK_DOOR:
            case ACACIA_DOOR:
            case BIRCH_DOOR:
            case IRON_DOOR:
            case JUNGLE_DOOR:
            case SPRUCE_DOOR:
            case ACACIA_FENCE_GATE:
            case BIRCH_FENCE_GATE:
            case DARK_OAK_FENCE_GATE:
            case JUNGLE_FENCE_GATE:
            case SPRUCE_FENCE_GATE:
                return PermissableAction.DOOR;
            case CHEST:
            case ENDER_CHEST:
            case TRAPPED_CHEST:
            case DISPENSER:
            case DROPPER:
            case FURNACE:
            case HOPPER:
            case ANVIL:
            case BREWING_STAND:
                return PermissableAction.CONTAINER;
            default:
                return null;
        }
    }

    /*
     * Faction Chest Logger
     */
    @EventHandler
    public void onPlayerInteractInChest(InventoryClickEvent event) {

        Player player = (Player) event.getWhoClicked();
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = fPlayer.getFaction();
        String chestTitle = getFactionChestTitle(fPlayer);

        if (event.getClickedInventory() == null || event.getView().getTitle() == null) return;
        if (!event.getView().getTitle().equalsIgnoreCase(chestTitle)) return;

        if (event.getClick() == ClickType.UNKNOWN) {
            event.setCancelled(true);
            return;
        }

        ItemStack currentItem = event.getCurrentItem();
        if (event.getClick() == ClickType.NUMBER_KEY) currentItem = event.getClickedInventory().getItem(event.getSlot());

        Material currentItemType = currentItem != null ? currentItem.getType() : Material.AIR;
        ItemStack cursorItem = event.getCursor();

        if (event.getClick() == ClickType.NUMBER_KEY) cursorItem = player.getInventory().getItem(event.getHotbarButton());

        Material cursorItemType = cursorItem != null ? cursorItem.getType() : Material.AIR;

        if (fPlayer.getFaction().isSystemFaction() || !faction.getId().equalsIgnoreCase(fPlayer.getFaction().getId())) {
            player.closeInventory();
            return;
        }

        if (event.getClickedInventory() == null) return;

        if (event.getView().getTitle().equalsIgnoreCase(chestTitle) && !event.getClick().isShiftClick()) {

            if (event.getClickedInventory().getType() == InventoryType.PLAYER) return;

            if (currentItemType != Material.AIR) {
                Inventory ours = faction.getChestInventory();
                if (event.getClickedInventory() == ours) {
                    if (ours == null || !ours.contains(currentItem)) {
                        event.setCancelled(true);
                        player.closeInventory();
                        return;
                    }
                }
                Records.getInstance().addRecord(faction, FactionAction.CHEST, new FactionChestAction(player, false, currentItem));
            } else if (cursorItemType != Material.AIR && !event.isShiftClick()) {
                Records.getInstance().addRecord(faction, FactionAction.CHEST, new FactionChestAction(player, true, cursorItem));
            }
        } else if (event.isShiftClick() && currentItemType != Material.AIR) {

            if (event.getClickedInventory().getViewers().get(0).getOpenInventory().getTitle().equalsIgnoreCase(chestTitle)) {
                Records.getInstance().addRecord(faction, FactionAction.CHEST, new FactionChestAction(player, false, currentItem));
            } else {
                Records.getInstance().addRecord(faction, FactionAction.CHEST, new FactionChestAction(player, true, currentItem));
            }
        }
    }

    String getFactionChestTitle(FPlayer fPlayer) {
        return AdvancedMessage.legacyString(
                AtlasConfig.getInstance().getFaction().getChestTitle(),
                new Refactor("<faction>", fPlayer.getFaction().getTag())
        );
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerJoin(PlayerJoinEvent event) {

        Player player = event.getPlayer();

        HeadBuilder.getInstance().cache(player);
        FlyParticles flyParticles = FactionsPlugin.getInstance().getFlyParticles();
        if (flyParticles != null) flyParticles.addPlayer(player);
        initPlayer(player);
    }

    private void initPlayer(Player player) {
        // Make sure that all online players do have a fplayer.
        FPlayer me = FPlayers.getInstance().getByPlayer(player);
        ((MemoryFPlayer) me).setName(player.getName());

        // Update the lastLoginTime for this fplayer
        me.setLastLoginTime(System.currentTimeMillis());

        // Store player's current FLocation and notify them where they are
        me.setLastStoodAt(new FLocation(player.getLocation()));

        me.login(); // set kills / deaths

        // Check for Faction announcements. Let's delay this so they actually see it.
        FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                "unread-announcements",
                player,
                33L,
                () -> {
            if (me.isOnline()) me.getFaction().sendUnreadAnnouncements(me);
        });

        Faction myFaction = me.getFaction();

        if (!myFaction.isWilderness()) {
            for (FPlayer other : myFaction.getFPlayersWhereOnline(true)) {
                if (other != me && other.getSetting(SettingsMenu.FactionSettings.LOGIN_MONITOR)) TL.FACTION_LOGIN.send(other,
                        new Refactor("<player>", me.getName()),
                        new Refactor("<balance>", EconomyHook.getInstance().getBalance(me)));
            }
        }

        if (me.isSpyingChat() && !player.hasPermission(Permission.CHATSPY.node)) {
            me.setSpyingChat(false);
            TL.print(Level.INFO, "Found <player> spying chat without permission on login. Disabled their chat spying.", new Refactor("<player>", player.getName()));
        }

        if (me.isAdminBypassing() && !player.hasPermission(Permission.BYPASS.node)) {
            me.setIsAdminBypassing(false);
            TL.print(Level.INFO, "Found <player> on admin Bypass without permission on login. Disabled it for them.", new Refactor("<player>", player.getName()));
        }


        // If they have the permission, don't let them autoleave. Bad inverted setter :\
        me.setAutoLeave(!player.hasPermission(Permission.AUTO_LEAVE_BYPASS.node));
        me.setTakeFallDamage(true);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerQuit(PlayerQuitEvent event) {

        Player player = event.getPlayer();
        FPlayer me = FPlayers.getInstance().getByPlayer(player);

        FactionsPlugin.getInstance().clearPlayerRuntimeState(me);

        // Make sure player's power is up to date when they log off.
        me.getPower();
        // and update their last login time to point to when the logged off, for auto-remove routine
        me.setLastLoginTime(System.currentTimeMillis());
        // cache kills / deaths
        me.logout();

        // if player is waiting for fstuck teleport but leaves, remove
        UUID playerId = player.getUniqueId();
        if (Cache.getInstance().hasFactionStuck(playerId)) {
            TL.COMMAND_STUCK_CANCELLED.send(me);
            Cache.getInstance().clearFactionStuck(playerId);
        }

        Faction myFaction = me.getFaction();
        if (!myFaction.isWilderness()) myFaction.memberLoggedOff();

        if (!myFaction.isWilderness()) {
            for (FPlayer member : myFaction.getFPlayersWhereOnline(true)) {
                if (member != me && member.getSetting(SettingsMenu.FactionSettings.LOGIN_MONITOR)) {
                    TL.FACTION_LOGOUT.send(member,
                            new Refactor("<player>", me.getName()),
                            new Refactor("<balance>", EconomyHook.getInstance().getBalance(me))
                    );
                }
            }
        }
    }

    // RECODE
    @EventHandler
    public void onInspect(PlayerInteractEvent e) {
        if (e.getAction().name().contains("BLOCK")) {
            FPlayer fplayer = FPlayers.getInstance().getByPlayer(e.getPlayer());
            if (!fplayer.isInspectMode()) return;
            e.setCancelled(true);
            if (!fplayer.isAdminBypassing()) {
                if (!fplayer.hasFaction()) {
                    fplayer.setInspectMode(false);
                    TL.COMMAND_INSPECT_DISABLED_NOFAC.send(fplayer);
                    return;
                }
                if (fplayer.getFaction() != Board.getInstance().getFactionAt(new FLocation(e.getPlayer().getLocation()))) {
                    TL.COMMAND_INSPECT_NOTINCLAIM.send(fplayer);
                    return;
                }
            } else TL.COMMAND_INSPECT_BYPASS.send(fplayer);
            List<BlockHistoryEntry> info = BlockHistoryHook.getInstance().lookup(e.getClickedBlock(), 0);
            if (info.size() == 0) {
                e.getPlayer().sendMessage(TL.COMMAND_INSPECT_NODATA.toString());
                return;
            }
            Player player = e.getPlayer();
            player.sendMessage(TL.COMMAND_INSPECT_HEADER.toString().replace("{x}", e.getClickedBlock().getX() + "")
                    .replace("{y}", e.getClickedBlock().getY() + "")
                    .replace("{z}", e.getClickedBlock().getZ() + ""));
            String rowFormat = TL.COMMAND_INSPECT_ROW.toString();
            for (int i = 0; i < info.size(); i++) {
                BlockHistoryEntry row = info.get(i);
                player.sendMessage(rowFormat
                        .replace("{time}", Times.getDurationBreakdown(row.getTime()))
                        .replace("{action}", row.getAction())
                        .replace("{player}", row.getPlayer())
                        .replace("{block-type}", row.getBlockType()));
            }
        }
    }

    /*
     * Disabling Enderpearl Flying
     */
    @EventHandler
    public void onPearl(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack itemStack = event.getItem();

        if (itemStack == null || itemStack.getType() == null || itemStack.getType() != Material.ENDER_PEARL) return;

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        if (fPlayer.isFlying() && Conf.noEnderpearlsInFly) {
            TL.COMMAND_FLY_NO_EPEARL.send(player);
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {

        if (event.getAction().equals(Action.LEFT_CLICK_AIR) || event.getAction().equals(Action.LEFT_CLICK_BLOCK)) return;

        Block block = event.getClickedBlock();
        Player player = event.getPlayer();

        if (block == null) return;

        Material type;
        if (event.getItem() != null) {
            // Convert 1.8 Material Names -> 1.14
            type = XMaterial.matchXMaterial(event.getItem().getType().toString()).get().parseMaterial();
        } else {
            type = null;
        }

        // territoryBypasssProtectedMaterials totally bypass the protection system
        if (Conf.territoryBypasssProtectedMaterials.contains(block.getType())) return;
        // Do type null checks so if XMaterial has a parsing issue and fills null as a value it will not bypass.
        // territoryCancelAndAllowItemUseMaterial bypass the protection system but only if they're not clicking on territoryDenySwitchMaterials
        // if they're clicking on territoryDenySwitchMaterials, let the protection system handle the permissions
        if (type != null && !Conf.territoryDenySwitchMaterials.contains(block.getType()) && Conf.territoryCancelAndAllowItemUseMaterial.contains(type)) return;

        if (GetPermissionFromUsableBlock(block.getType()) != null) {
            if (!canPlayerUseBlock(player, block, false)) {
                event.setCancelled(true);
                event.setUseInteractedBlock(Event.Result.DENY);
                return;
            }
        }

        if (event.getItem() != null && event.getItem().getType() != null
                && Compatibility.get().isArmor(event.getItem())) return;

        if (type != null && !playerCanUseItemHere(player, block.getLocation(), event.getItem().getType(), false, PermissableAction.BUILD)) {

            FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

            FPlayerBlockCancelEvent fPlayerBlockCancelEvent = new FPlayerBlockCancelEvent(fPlayer, fPlayer.getFaction(), event.getItem(), event.getClickedBlock());

            Bukkit.getPluginManager().callEvent(fPlayerBlockCancelEvent);

            if (!fPlayerBlockCancelEvent.isCancelled()) {
                event.setCancelled(true);
                event.setUseInteractedBlock(Event.Result.DENY);
            }
        }
    }

    @EventHandler
    public void onPlayerBoneMeal(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        Player player = event.getPlayer();
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && block.getType() == XMaterial.GRASS_BLOCK.parseMaterial() && event.hasItem() && event.getItem().getType() == XMaterial.BONE_MEAL.parseMaterial()) {
            if (!FactionsBlockListener.playerCanBuildDestroyBlock(event.getPlayer(), block.getLocation(), PermissableAction.BUILD.name(), true)) {
                FPlayer fPlayer = FPlayers.getInstance().getById(event.getPlayer().getUniqueId().toString());
                Faction faction = fPlayer.getFaction();

                TL.ACTIONS_NOPERMISSION.send(player,
                        new Refactor("<faction>", faction.getTag(fPlayer.getFaction())),
                        new Refactor("<action>", "use bone meal"));
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerRespawn(PlayerRespawnEvent event) {

        Player player = event.getPlayer();
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

        fPlayer.getPower();  // update power, so they won't have gained any while dead

        Location home = fPlayer.getFaction().getHome();

        if (PermissableAction.HOME.assertAccess(fPlayer) && Conf.homesEnabled && Conf.homesTeleportToOnDeath && home != null && (Conf.homesRespawnFromNoPowerLossWorlds || !Conf.worldsNoPowerLoss.contains(event.getPlayer().getWorld().getName()))) {
            event.setRespawnLocation(home);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerBucketEmpty(PlayerBucketEmptyEvent event) {
        Block block = event.getBlockClicked();
        Player player = event.getPlayer();

        if (!playerCanUseItemHere(player, block.getLocation(), event.getBucket(), false, PermissableAction.BUILD)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerBucketFill(PlayerBucketFillEvent event) {
        Block block = event.getBlockClicked();
        Player player = event.getPlayer();

        if (!playerCanUseItemHere(player, block.getLocation(), event.getBucket(), false, PermissableAction.DESTROY)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFactionDisband(FactionDisbandEvent event) {
        Faction faction = event.getFaction();
        // Finish each active raid while both sides still exist, then discard the departing side's log.
        synchronized (Factions.getInstance()) {
            Faction target = faction.getRaiding();
            if (target != null && target.getRaider() == faction) target.endRaidTimer();
            faction.endRaidTimer();
        }
        Records.getInstance().clearRecords(faction);
    }
}
