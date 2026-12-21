package com.massivecraft.factions.listeners;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.commands.misc.CmdChest;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.databases.Cache;
import com.massivecraft.factions.event.FPlayerBlockCancelEvent;
import com.massivecraft.factions.event.FactionDisbandEvent;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryEntry;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryHook;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.menus.FactionChestMenu;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.structure.FactionChest;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.tasks.FlyParticles;
import com.massivecraft.factions.util.HeadBuilder;
import com.massivecraft.factions.util.TextUtil;
import com.massivecraft.factions.util.Times;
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
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryInteractEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Level;

public class FactionsPlayerListener implements Listener {

    private final FactionChestTransactions chestTransactions = new FactionChestTransactions();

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
        FPlayer member = FPlayers.getInstance().getByPlayer(player);
        TL denial = CommandRestrictions.forPlayer(player, member).denial(fullCmd);
        if (denial == null) return false;

        String command = fullCmd.startsWith("/") ? fullCmd : "/" + fullCmd;
        denial.send(member, new Refactor("<command>", command.toLowerCase(Locale.ROOT)));
        return true;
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

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteractInChest(InventoryClickEvent event) {
        Inventory top = event.getInventory();
        Inventory clicked = event.getClickedInventory();
        if (clicked == null || !validateChestAccess(event)) return;
        if (event.getClick() == ClickType.UNKNOWN) {
            event.setCancelled(true);
            return;
        }

        Player player = (Player) event.getWhoClicked();
        ItemStack current = event.getCurrentItem();
        if (clicked.getType() != InventoryType.PLAYER && current != null
                && current.getType() != Material.AIR && !top.contains(current)) {
            rejectChestInteraction(event, player, top);
            return;
        }

        FactionSettings settings = AtlasConfig.getInstance().getFaction();
        if (!settings.hasChestBlacklist()) return;
        if (clicked.getType() != InventoryType.PLAYER && "PLACE_FROM_BUNDLE".equals(event.getAction().name())) {
            // The cursor is the bundle, not the stack selected for placement.
            event.setCancelled(true);
            TL.COMMAND_CHEST_UNPACK.send(player);
        } else if (settings.isChestItemBlacklisted(FactionChestTransactions.incomingItem(event, player))) {
            event.setCancelled(true);
            TL.COMMAND_CHEST_BLACKLISTED.send(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChestDrag(InventoryDragEvent event) {
        if (!FactionChestTransactions.touchesChest(event) || !validateChestAccess(event)) return;
        if (AtlasConfig.getInstance().getFaction().isChestItemBlacklisted(event.getOldCursor())) {
            event.setCancelled(true);
            TL.COMMAND_CHEST_BLACKLISTED.send(event.getWhoClicked());
        }
    }

    // Use the inventory holder because InventoryView changes from a class to an interface across server versions.
    private boolean validateChestAccess(InventoryInteractEvent event) {
        Inventory top = event.getInventory();
        if (top.getType() != InventoryType.CHEST || !(event.getWhoClicked() instanceof Player)) return false;
        Player player = (Player) event.getWhoClicked();
        InventoryHolder holder = top.getHolder();
        if (!(holder instanceof FactionChest)) {
            // The admin preview is a read-only copy without a faction chest holder.
            Menu menu = Menu.getMenu(player);
            if (menu instanceof FactionChestMenu && menu.getInventory().equals(top)) event.setCancelled(true);
            return false;
        }

        CommandContext context = new CommandContext(player, Collections.emptyList(), "chest");
        CmdChest command = FactionsPlugin.getInstance().getBaseCommand().cmdChest;
        if (context.faction.isSystemFaction() || ((FactionChest) holder).getFaction() != context.faction
                || context.faction.getChestInventory().getHolder() != holder
                || !command.isEnabled(context) || !command.requirements.computeRequirements(context, false)) {
            rejectChestInteraction(event, player, top);
            return false;
        }
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void recordChestClick(InventoryClickEvent event) {
        if (event.getClickedInventory() == null || !(event.getWhoClicked() instanceof Player)) return;
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof FactionChest)) return;
        chestTransactions.record(event, (FactionChest) holder, (Player) event.getWhoClicked());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void recordChestDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof FactionChest)) return;
        chestTransactions.record(event, (FactionChest) holder, (Player) event.getWhoClicked());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChestClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof FactionChest) chestTransactions.finishBundleClick((FactionChest) holder);
    }

    private void rejectChestInteraction(InventoryInteractEvent event, Player player, Inventory chest) {
        event.setCancelled(true);
        // Closing a view during a click can interfere with Bukkit's inventory transaction.
        FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                "invalid-chest-" + player.getUniqueId(), player, 1L, () -> {
                    if (chest.getViewers().contains(player)) player.closeInventory();
                });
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
        GatewayBridge.recheckPortal(me, false);

        // Update the lastLoginTime for this fplayer
        me.setLastLoginTime(GameTime.millis());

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

        GatewayBridge.recheckPortal(me, true);
        FactionsPlugin.getInstance().clearPlayerRuntimeState(me);

        // Make sure player's power is up to date when they log off.
        me.getPower();
        // and update their last login time to point to when the logged off, for auto-remove routine
        me.setLastLoginTime(GameTime.millis());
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

        ItemStack item = event.getItem();
        Material held = item == null ? null : item.getType();
        // A new server can expose materials before XSeries knows their names.
        Material type = held == null ? null : XMaterial.matchXMaterial(held.name())
                .map(XMaterial::parseMaterial).orElse(held);

        if (Conf.territoryBypasssProtectedMaterials.contains(block.getType())) return;
        // A permitted item still needs the normal block check on a protected switch or container.
        if (type != null && !Conf.territoryDenySwitchMaterials.contains(block.getType())
                && Conf.territoryCancelAndAllowItemUseMaterial.contains(type)) return;

        if (GetPermissionFromUsableBlock(block.getType()) != null) {
            if (!canPlayerUseBlock(player, block, false)) {
                event.setCancelled(true);
                event.setUseInteractedBlock(Event.Result.DENY);
                return;
            }
        }

        if (held != null && Compatibility.get().isArmor(item)) return;

        if (held != null && !playerCanUseItemHere(player, block.getLocation(), held, false, PermissableAction.BUILD)) {

            FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

            FPlayerBlockCancelEvent fPlayerBlockCancelEvent = new FPlayerBlockCancelEvent(fPlayer, fPlayer.getFaction(), item, block);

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
