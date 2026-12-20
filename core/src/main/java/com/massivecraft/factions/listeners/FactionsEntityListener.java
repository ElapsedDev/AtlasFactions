package com.massivecraft.factions.listeners;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.databases.Cache;
import com.massivecraft.factions.event.PowerLossEvent;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.competition.RaidReports;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.tasks.FlyControl;
import com.massivecraft.factions.util.MiscUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingBreakEvent.RemoveCause;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public class FactionsEntityListener implements Listener {

    private static final Set<PotionEffectType> BAD_POTION_EFFECTS = createBadPotionEffects();

    @SuppressWarnings("deprecation")
    private static Set<PotionEffectType> createBadPotionEffects() {
        Set<PotionEffectType> effects = new LinkedHashSet<>();
        addEffect(effects, "BLINDNESS", null);
        addEffect(effects, "NAUSEA", "CONFUSION");
        addEffect(effects, "INSTANT_DAMAGE", "HARM");
        addEffect(effects, "HUNGER", null);
        addEffect(effects, "POISON", null);
        addEffect(effects, "SLOWNESS", "SLOW");
        addEffect(effects, "WEAKNESS", null);
        addEffect(effects, "WITHER", null);
        return effects;
    }

    @SuppressWarnings("deprecation")
    private static void addEffect(Set<PotionEffectType> effects, String primary, String legacy) {
        PotionEffectType type = PotionEffectType.getByName(primary);
        if (type == null && legacy != null) type = PotionEffectType.getByName(legacy);
        if (type != null) effects.add(type);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMemberDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        MemberActivity.record(FPlayers.getInstance().getByPlayer(victim), ActivityMetric.DEATHS, 1);
        Player killer = victim.getKiller();
        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            FPlayer credited = FPlayers.getInstance().getByPlayer(killer);
            MemberActivity.record(credited, ActivityMetric.KILLS, 1);
            RaidReports.recordKill(credited, FPlayers.getInstance().getByPlayer(victim), victim.getLocation());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityDeath(PlayerDeathEvent event) {

        Player player = event.getEntity();
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = Board.getInstance().getFactionAt(new FLocation(player.getLocation()));

        PowerLossEvent powerLossEvent = new PowerLossEvent(faction, fPlayer);
        // Check for no power loss conditions
        if (faction.isWarZone()) {
            // war zones always override worldsNoPowerLoss either way, thus this layout
            if (!Conf.warZonePowerLoss) {
                TL.PLAYER_POWER_NOLOSS_WARZONE.send(player);
                powerLossEvent.setCancelled(true);
            }
            if (Conf.worldsNoPowerLoss.contains(player.getWorld().getName())) {
                TL.PLAYER_POWER_LOSS_WARZONE.send(player);
            }
        } else if (faction.isWilderness()
                && !Conf.wildernessPowerLoss
                && !Conf.worldsNoWildernessProtection.contains(player.getWorld().getName())) {
            TL.PLAYER_POWER_NOLOSS_WILDERNESS.send(player);
            powerLossEvent.setCancelled(true);
        } else if (Conf.worldsNoPowerLoss.contains(player.getWorld().getName())) {
            TL.PLAYER_POWER_NOLOSS_WORLD.send(player);
            powerLossEvent.setCancelled(true);
        } else {
            TL.PLAYER_POWER_NOW.send(
                    player,
                    new Refactor("<power>", fPlayer.getPowerRounded()),
                    new Refactor("<max>", fPlayer.getPowerMaxRounded())
            );
        }

        // call Event
        Bukkit.getPluginManager().callEvent(powerLossEvent);

        // Call player onDeath if the event is not cancelled
        if (!powerLossEvent.isCancelled()) fPlayer.onDeath();

        // Send the message from the powerLossEvent
        String message = powerLossEvent.getMessage();
        if (message != null && !message.isEmpty() && fPlayer != null) {
            TL.message(
                    player,
                    message,
                    new Refactor("<power>", fPlayer.getPowerRounded()),
                    new Refactor("<max>", fPlayer.getPowerMaxRounded())
            );
        }
    }

    /**
     * Who can I hurt? I can never hurt members or allies. I can always hurt enemies. I can hurt neutrals as long as
     * they are outside their own territory.
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {

        if (event instanceof EntityDamageByEntityEvent) {

            EntityDamageByEntityEvent sub = (EntityDamageByEntityEvent) event;

            if (!this.canDamagerHurtDamagee(sub, true)) {
                event.setCancelled(true);
            }
            // event is not cancelled by factions

            Entity damagee = sub.getEntity();
            Entity damager = sub.getDamager();
            if (damagee instanceof Player) {
                if (damager instanceof Player) {
                    FPlayer fDamager = FPlayers.getInstance().getByPlayer((Player) damager);
                    FPlayer fDamagee = FPlayers.getInstance().getByPlayer((Player) damagee);
                    if (fDamagee.getRelationTo(fDamager) == Relation.ALLY
                            || fDamagee.getRelationTo(fDamager) == Relation.TRUCE
                            || fDamagee.getFaction() == fDamager.getFaction()) {
                        return;
                    }
                } else {

                    // this triggers if damagee is a player and damager is  mob ( so like if a skeleton hits u )
                    if (damager instanceof Projectile) {
                        // this will trigger if the damager is a projectile
                        if (((Projectile) damager).getShooter() instanceof Player) {
                            Player damagerPlayer = (Player) ((Projectile) damager).getShooter();
                            FPlayer fDamager = FPlayers.getInstance().getByPlayer(damagerPlayer);
                            FPlayer fDamagee = FPlayers.getInstance().getByPlayer((Player) damagee);
                            Relation relation = fDamager.getRelationTo(fDamagee);

                            if (relation == Relation.ALLY
                                    || relation == Relation.TRUCE
                                    || fDamager.getFaction() == fDamagee.getFaction()) {
                                // this should disable the fly so
                                return;
                            }
                        } else {
                            // this should trigger if the attacker shootin the arrow is a mob
                            return;
                        }

                    }
                }
            } else {
                // Protect armor stands/item frames from being damaged in protected territories
                if (damagee.getType() == EntityType.ITEM_FRAME || damagee.getType() == EntityType.ARMOR_STAND) {
                    // Manage projectiles launched by players
                    if (damager instanceof Projectile && ((Projectile) damager).getShooter() instanceof Entity) {
                        damager = (Entity) ((Projectile) damager).getShooter();
                    }

                    // Run the check for a player
                    if (damager instanceof Player) {
                        // Generate the action message.
                        String entityAction;

                        if (damagee.getType() == EntityType.ITEM_FRAME) {
                            entityAction = "item frames";
                        } else {
                            entityAction = "armor stands";
                        }

                        if (!FactionsBlockListener.playerCanBuildDestroyBlock(
                                (Player) damager,
                                damagee.getLocation(),
                                "destroy " + entityAction,
                                false
                        )) {
                            event.setCancelled(true);
                        }
                    } else {
                        // we don't want to let mobs/arrows destroy item frames/armor stands
                        // so we only have to run the check as if there had been an explosion at the damager location
                        if (!FactionsExplosionListener.canExplosionDestroy(damager, damagee.getLocation().getBlock())) {
                            event.setCancelled(true);
                        }
                    }

                    // we don't need to go after
                    return;
                }

                //this one should trigger if something other than a player takes damage
                if (damager instanceof Player) {
                    // now itll only go here if the damage is dealt by a player
                    return;
                    // we cancel it so fly isnt removed when you hit a mob etc
                }
            }
            if (damagee instanceof Player) {
                cancelFStuckTeleport((Player) damagee);
                FPlayer fplayer = FPlayers.getInstance().getByPlayer((Player) damagee);
                FlyControl.disableFly(fplayer);
                if (fplayer.isInspectMode()) {
                    fplayer.setInspectMode(false);
                    TL.COMMAND_INSPECT_DISABLED_MSG.send(fplayer);
                }
            }
            if (damager instanceof Player) {
                cancelFStuckTeleport((Player) damager);
                FPlayer fplayer = FPlayers.getInstance().getByPlayer((Player) damager);
                FlyControl.disableFly(fplayer);
                if (fplayer.isInspectMode()) {
                    fplayer.setInspectMode(false);
                    TL.COMMAND_INSPECT_DISABLED_MSG.send(fplayer);
                }
            }
        } else if (Conf.safeZonePreventAllDamageToPlayers && isPlayerInSafeZone(event.getEntity())) {
            // Players can not take any damage in a Safe Zone
            event.setCancelled(true);
        } else if (event.getCause() == EntityDamageEvent.DamageCause.FALL && event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
            if (fPlayer != null && !fPlayer.shouldTakeFallDamage()) {
                event.setCancelled(true); // Falling after /f fly
            }
        }

        // entity took generic damage?
        Entity entity = event.getEntity();
        if (entity instanceof Player) {
            Player player = (Player) entity;
            FPlayer me = FPlayers.getInstance().getByPlayer(player);
            cancelFStuckTeleport(player);
            if (me.isWarmingUp()) {
                me.clearWarmup();
                TL.WARMUPS_CANCELLED.send(me);
            }
        }
    }

    public void cancelFStuckTeleport(Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        if (Cache.getInstance().hasFactionStuck(uuid)) {
            TL.COMMAND_STUCK_CANCELLED.send(player);
            Cache.getInstance().clearFactionStuck(uuid);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPotionSplashEvent(PotionSplashEvent event) {
        // see if the potion has a harmful effect
        boolean harmfulPotion = false;
        for (PotionEffect effect : event.getPotion().getEffects()) {
            if (BAD_POTION_EFFECTS.contains(effect.getType())) {
                harmfulPotion = true;
                break;
            }
        }
        if (!harmfulPotion) {
            return;
        }

        ProjectileSource thrower = event.getPotion().getShooter();
        if (!(thrower instanceof Entity)) {
            return;
        }

        // scan through affected entities to make sure they're all valid targets
        for (LivingEntity target : event.getAffectedEntities()) {
            EntityDamageByEntityEvent sub = new EntityDamageByEntityEvent(
                    (Entity) thrower,
                    target,
                    EntityDamageEvent.DamageCause.CUSTOM,
                    0.0
            );
            if (!this.canDamagerHurtDamagee(sub, true)) {
                // The affected-entity list is immutable, but zero intensity removes the effect.
                event.setIntensity(target, 0.0);
            }
        }
    }

    public boolean isPlayerInSafeZone(Entity damagee) {
        if (!(damagee instanceof Player)) {
            return false;
        }
        return Board.getInstance().getFactionAt(new FLocation(damagee.getLocation())).isSafeZone();
    }

    public boolean canDamagerHurtDamagee(EntityDamageByEntityEvent sub) {
        return canDamagerHurtDamagee(sub, true);
    }

    public boolean canDamagerHurtDamagee(EntityDamageByEntityEvent sub, boolean notify) {
        Entity damager = sub.getDamager();
        Entity damagee = sub.getEntity();

        if (!(damagee instanceof Player)) return true;

        FPlayer defender = FPlayers.getInstance().getByPlayer((Player) damagee);
        if (defender == null) return true;

        Player defenderPlayer = defender.getPlayer();
        if (defenderPlayer == null) return true;

        Location defenderLocation = defenderPlayer.getLocation();
        Faction defenderLocationFaction = Board.getInstance().getFactionAt(
                new FLocation(defenderLocation)
        );

        // for damage caused by projectiles, getDamager() returns the projectile... what we need to know is the source
        if (damager instanceof Projectile) {
            Projectile projectile = (Projectile) damager;

            if (!(projectile.getShooter() instanceof Entity)) {
                return true;
            }

            damager = (Entity) projectile.getShooter();
        }

        // Self Damage such as pearling and stuff..
        if (damager == damagee) {
            return true;
        }

        // Players can not take attack damage in a SafeZone, or possibly peaceful territory
        if (defenderLocationFaction.noPvPInTerritory()) {
            if (damager instanceof Player) {
                if (notify) {
                    FPlayer attacker = FPlayers.getInstance().getByPlayer((Player) damager);
                    String territoryName = defenderLocationFaction.isSafeZone()
                            ? TL.REGION_SAFEZONE.toString()
                            : TL.REGION_PEACEFUL.toString();
                    TL.PLAYER_CANTHURT.send(
                            attacker,
                            new Refactor("<faction>", territoryName)
                    );
                }
                return false;
            }
            return !defenderLocationFaction.noMonstersInTerritory();
        }

        if (!(damager instanceof Player)) return true;

        FPlayer attacker = FPlayers.getInstance().getByPlayer((Player) damager);
        if (attacker == null || attacker.getPlayer() == null) return true;

        if (Conf.playersWhoBypassAllProtection.contains(attacker.getName())) return true;

        if (attacker.hasLoginPvpDisabled()) {

            if (notify) {
                TL.PLAYER_PVP_LOGIN.send(
                        attacker,
                        new Refactor("<time>", Conf.noPVPDamageToOthersForXSecondsAfterLogin)
                );
            }

            return false;
        }

        Faction locationFaction = Board.getInstance().getFactionAt(new FLocation(attacker));

        // The defender is not in a safe zone, but the attacker may be standing in one.
        if (locationFaction.noPvPInTerritory()) {

            if (notify) {
                String territoryName = locationFaction.isSafeZone()
                        ? TL.REGION_SAFEZONE.toString()
                        : TL.REGION_PEACEFUL.toString();
                TL.PLAYER_CANTHURT.send(
                        attacker,
                        new Refactor("<faction>", territoryName)
                );
            }

            return false;
        }

        if (locationFaction.isWarZone() && Conf.warZoneFriendlyFire) return true;

        if (Conf.worldsIgnorePvP.contains(defenderLocation.getWorld().getName())) return true;


        Faction defendingFaction = defender.getFaction();
        Faction attackingFaction = attacker.getFaction();

        if (attackingFaction.isWilderness() && Conf.disablePVPForFactionlessPlayers) {

            if (notify) TL.PLAYER_PVP_REQUIREFACTION.send(attacker);

            return false;
        } else if (defendingFaction.isWilderness()) {
            if (defenderLocationFaction == attackingFaction
                    && Conf.enablePVPAgainstFactionlessInAttackersLand) {
                // Allow PVP vs. Factionless in attacker's faction territory
                return true;
            } else if (Conf.disablePVPForFactionlessPlayers) {
                if (notify) {
                    TL.PLAYER_PVP_FACTIONLESS.send(attacker);
                }
                return false;
            }
        }

        Relation relation = defendingFaction.getRelationTo(attackingFaction);

        // You can not hurt neutral factions
        if (Conf.disablePVPBetweenNeutralFactions && relation.isNeutral()) {
            if (notify) {
                TL.PLAYER_PVP_NEUTRAL.send(attacker);
            }
            return false;
        }

        // Players without faction may be hurt anywhere
        if (!defender.hasFaction()) {
            return true;
        }

        // You can never hurt faction members or allies
        if (relation.isMember() || relation.isAlly()) {
            if (relation.isMember()
                    && attacker.getSetting(SettingsMenu.FactionSettings.FRIENDLY_FIRE)
                    && defender.getSetting(SettingsMenu.FactionSettings.FRIENDLY_FIRE)) {
                return true;
            }
            if (notify) {
                TL.PLAYER_PVP_CANTHURT.send(
                        attacker,
                        new Refactor("<player>", defender.describeTo(attacker))
                );
            }
            return false;
        }

        boolean ownTerritory = defender.isInOwnTerritory();

        // You can not hurt neutrals in their own territory.
        if (ownTerritory && relation.isNeutral()) {
            if (notify) {
                TL.PLAYER_PVP_NEUTRALFAIL.send(attacker, new Refactor("<player>", defender.describeTo(attacker)));
                TL.PLAYER_PVP_TRIED.send(defender, new Refactor("<player>", attacker.describeTo(defender, true)));
            }
            return false;
        }

        return true;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityTarget(EntityTargetEvent event) {
        // if there is a target
        Entity target = event.getTarget();
        if (target == null) {
            return;
        }

        // We are interested in blocking targeting for certain mobs:
        if (!Conf.safeZoneNerfedCreatureTypes.contains(MiscUtil.creatureTypeFromEntity(event.getEntity()))) {
            return;
        }

        // in case the target is in a safe zone.
        if (Board.getInstance().getFactionAt(new FLocation(target.getLocation())).noMonstersInTerritory()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPaintingBreak(HangingBreakEvent event) {
        if (event.getCause() == RemoveCause.EXPLOSION) {
            Location location = event.getEntity().getLocation();
            Faction faction = Board.getInstance().getFactionAt(new FLocation(location));

            boolean online = faction.hasPlayersOnline();

            if ((faction.isWilderness()
                    && !Conf.worldsNoWildernessProtection.contains(location.getWorld().getName())
                    && (Conf.wildernessBlockCreepers
                    || Conf.wildernessBlockFireballs
                    || Conf.wildernessBlockTNT))
                    || (faction.isNormal()
                    && (online
                    ? (Conf.territoryBlockCreepers
                    || Conf.territoryBlockFireballs
                    || Conf.territoryBlockTNT)
                    : (Conf.territoryBlockCreepersWhenOffline
                    || Conf.territoryBlockFireballsWhenOffline
                    || Conf.territoryBlockTNTWhenOffline)))
                    || (faction.isWarZone()
                    && (Conf.warZoneBlockCreepers
                    || Conf.warZoneBlockFireballs
                    || Conf.warZoneBlockTNT))
                    || faction.isSafeZone()) {
                // explosion which needs prevention
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onHangerBreak(HangingBreakByEntityEvent event) {
        if (!(event.getRemover() instanceof Player)) return;
        Player player = (Player) event.getRemover();

        if (event.getEntity().getType() == EntityType.PAINTING
                || event.getEntity().getType() == EntityType.ITEM_FRAME) {
            if (!FactionsBlockListener.playerCanBuildDestroyBlock(
                    player,
                    event.getEntity().getLocation(),
                    "destroy",
                    false
            )) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPaintingPlace(HangingPlaceEvent event) {
        if (event.getPlayer() == null) return;

        if (event.getEntity().getType() == EntityType.PAINTING
                || event.getEntity().getType() == EntityType.ITEM_FRAME) {
            if (!FactionsBlockListener.playerCanBuildDestroyBlock(
                    event.getPlayer(),
                    event.getBlock().getLocation(),
                    "build",
                    false
            )) {
                event.setCancelled(true);
                // Fix: update player's inventory to avoid items glitches
                event.getPlayer().updateInventory();
            }
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        Entity entity = event.getEntity();

        Location location = event.getBlock().getLocation();

        // for now, only interested in Enderman and Wither boss tomfoolery
        if (entity.getType() == EntityType.ENDERMAN) {
            if (stopEndermanBlockManipulation(location)) event.setCancelled(true);
        } else if (entity.getType() == EntityType.WITHER) {
            Faction faction = Board.getInstance().getFactionAt(new FLocation(location));
            // Wither block changes follow the existing fireball protection setting.
            if ((faction.isWilderness()
                    && Conf.wildernessBlockFireballs
                    && !Conf.worldsNoWildernessProtection.contains(location.getWorld().getName()))
                    || (faction.isNormal()
                    && (faction.hasPlayersOnline()
                    ? Conf.territoryBlockFireballs
                    : Conf.territoryBlockFireballsWhenOffline))
                    || (faction.isWarZone() && Conf.warZoneBlockFireballs)
                    || faction.isSafeZone()) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            if (event.getEntity() instanceof Player) {
                Player victim = (Player) event.getEntity();
                Player attacker = (Player) event.getDamager();
                FPlayer victimFPlayer = FPlayers.getInstance().getByPlayer(victim);
                FPlayer attackerFPlayer = FPlayers.getInstance().getByPlayer(attacker);
                if (attackerFPlayer.getRelationTo(victimFPlayer) == Relation.TRUCE) {
                    TL.PLAYER_PVP_CANTHURT.send(
                            attackerFPlayer,
                            new Refactor("<player>", victimFPlayer.describeTo(attackerFPlayer))
                    );
                    event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onBowHit(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Projectile) {
            if (event.getEntity() instanceof Player) {
                Projectile arrow = (Projectile) event.getDamager();
                if (arrow.getShooter() instanceof Player) {
                    Player damager = (Player) arrow.getShooter();
                    Player victim = (Player) event.getEntity();
                    FPlayer damagerFPlayer = FPlayers.getInstance().getByPlayer(damager);
                    FPlayer victimFPlayer = FPlayers.getInstance().getByPlayer(victim);
                    if (victimFPlayer.getRelationTo(damagerFPlayer) == Relation.TRUCE) {
                        TL.PLAYER_PVP_CANTHURT.send(
                                damagerFPlayer,
                                new Refactor("<player>", victimFPlayer.describeTo(damagerFPlayer))
                        );
                        event.setCancelled(true);
                    }
                    if (victimFPlayer.getRelationTo(damagerFPlayer) == Relation.ENEMY) {
                        if (victimFPlayer.isFlying()) {
                            victimFPlayer.setFFlying(false, true);
                        }
                    }
                }
            }
        }
    }

    // For disabling interactions with item frames in another faction's territory
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        // only need to check for item frames
        if (event.getRightClicked() == null) return;
        if (!event.getRightClicked().getType().equals(EntityType.ITEM_FRAME)) return;

        if (!FactionsBlockListener.playerCanBuildDestroyBlock(
                event.getPlayer(),
                event.getRightClicked().getLocation(),
                "build",
                false
        )) {
            event.setCancelled(true);
        }
    }

    private boolean stopEndermanBlockManipulation(Location location) {
        if (location == null) {
            return false;
        }
        // quick check to see if all Enderman deny options are enabled; if so, no need to check location
        if (Conf.wildernessDenyEndermanBlocks
                && Conf.territoryDenyEndermanBlocks
                && Conf.territoryDenyEndermanBlocksWhenOffline
                && Conf.safeZoneDenyEndermanBlocks
                && Conf.warZoneDenyEndermanBlocks) {
            return true;
        }

        FLocation fLocation = new FLocation(location);
        Faction claimFaction = Board.getInstance().getFactionAt(fLocation);

        if (claimFaction.isWilderness()) {
            return Conf.wildernessDenyEndermanBlocks;
        } else if (claimFaction.isNormal()) {
            return claimFaction.hasPlayersOnline()
                    ? Conf.territoryDenyEndermanBlocks
                    : Conf.territoryDenyEndermanBlocksWhenOffline;
        } else if (claimFaction.isSafeZone()) {
            return Conf.safeZoneDenyEndermanBlocks;
        } else if (claimFaction.isWarZone()) {
            return Conf.warZoneDenyEndermanBlocks;
        }

        return false;
    }
}
