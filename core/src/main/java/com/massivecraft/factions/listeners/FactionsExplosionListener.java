package com.massivecraft.factions.listeners;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.FactionPhase;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Wither;
import org.bukkit.entity.WitherSkull;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntitySpawnEvent;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class FactionsExplosionListener implements Listener {

    private final ConcurrentMap<UUID, String> tntOrigins = new ConcurrentHashMap<>();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTNTSpawn(EntitySpawnEvent event) {

        if (!(event.getEntity() instanceof TNTPrimed)) return;

        TNTPrimed tnt = (TNTPrimed) event.getEntity();
        Faction faction = getSourceFaction(tnt, event.getLocation());

        if (faction != null) tntOrigins.put(tnt.getUniqueId(), faction.getId());
    }

    @EventHandler
    public void onTNTDispense(BlockDispenseEvent event) {

        if (event.getItem().getType() != Material.TNT) return;
        if (!AtlasConfig.getInstance().getFaction().isGrace()) return;

        event.setCancelled(true);
    }

    @EventHandler
    public void onRaidTimerExplode(EntityExplodeEvent event) {

        Entity entity = event.getEntity();
        String sourceFactionId = entity instanceof TNTPrimed
                ? tntOrigins.remove(entity.getUniqueId())
                : null;
        AtlasConfig config = AtlasConfig.getInstance();
        FactionSettings factionSettings = config.getFaction();

        if (factionSettings.isGrace()) {
            event.setCancelled(true);
            return;
        }

        if (!(entity instanceof TNTPrimed)) return;

        FLocation explosionLocation = toFactionLocation(event.getLocation());

        if (explosionLocation == null) {
            event.setCancelled(true);
            return;
        }

        Faction raidee = Board.getInstance().getFactionAt(explosionLocation);
        Faction raider = sourceFactionId == null
                ? raidee
                : Factions.getInstance().getFactionById(sourceFactionId);
        boolean insideBaseRegion = raidee.isInsideBaseRegion(explosionLocation);

        if (raidee.isShieldActive() && insideBaseRegion) {
            event.setCancelled(true);
            return;
        }

        if (raidee.getId().equals(raider.getId())) {

            if (factionSettings.isTerritoryExplosionSafeCheck()) event.setCancelled(true);

            return;
        }

        if (raidee.isRaidTimerActive()
                && insideBaseRegion
                && !raider.getId().equals(raidee.getRaiderID())) {
            event.setCancelled(true);
            return;
        }

        if (raidee.isRaidTimerActive() || raider.isCurrentlyRaiding()) {
            raidee.resetRaidTimerStart();
            return;
        }

        if (raidee.isSystemFaction() || raider.isSystemFaction() || !insideBaseRegion) return;

        RaidSettings raidSettings = config.getRaid();

        if (System.currentTimeMillis() - raidee.getPreviousRaid() <= raidSettings.getCooldown()) {
            event.setCancelled(true);
            return;
        }

        raidee.startRaidTimer(raider);

        int defaultPhase = raidSettings.getDefaultPhase();
        FactionPhase configuredPhase = raidSettings.getPhases().get(defaultPhase);
        String phaseName = configuredPhase == null ? Integer.toString(defaultPhase) : configuredPhase.getName();
        Refactor faction = new Refactor("<faction>", raider.getTag());
        Refactor victim = new Refactor("<victim>", raidee.getTag());
        Refactor phase = new Refactor("<phase>", phaseName);

        for (Player player : raider.getOnlinePlayers()) {
            TL.message(
                    player,
                    AtlasConfig.getInstance().getRaid().getInitiateMessages(),
                    faction,
                    victim,
                    phase
            );
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {

        Entity boomer = event.getEntity();

        if (!canExplosionDestroy(boomer, event.getLocation().getBlock())) {
            event.setCancelled(true);
            return;
        }

        event.blockList().removeIf(block -> !canExplosionDestroy(boomer, block));

        if (event.blockList().isEmpty()
                || (!(boomer instanceof TNTPrimed) && !(boomer instanceof ExplosiveMinecart))
                || !Conf.handleExploitTNTWaterlog) return;

        Block center = event.getLocation().getBlock();

        if (!center.isLiquid()) return;

        breakNaturallyIfWeak(center.getRelative(0, 0, 1));
        breakNaturallyIfWeak(center.getRelative(0, 0, -1));
        breakNaturallyIfWeak(center.getRelative(0, 1, 0));
        breakNaturallyIfWeak(center.getRelative(0, -1, 0));
        breakNaturallyIfWeak(center.getRelative(1, 0, 0));
        breakNaturallyIfWeak(center.getRelative(-1, 0, 0));
    }

    private Faction getSourceFaction(TNTPrimed tnt, Location spawnLocation) {

        Entity source = tnt.getSource();

        if (source instanceof Player) {
            FPlayer fPlayer = FPlayers.getInstance().getByPlayer((Player) source);
            if (fPlayer != null) return fPlayer.getFaction();
        }

        FLocation factionLocation = toFactionLocation(spawnLocation);
        return factionLocation == null ? null : Board.getInstance().getFactionAt(factionLocation);
    }

    private FLocation toFactionLocation(Location location) {

        World world = location.getWorld();
        if (world == null) return null;

        return new FLocation(
                world.getName(),
                FLocation.blockToChunk(location.getBlockX()),
                FLocation.blockToChunk(location.getBlockZ()),
                0L
        );
    }

    static boolean canExplosionDestroy(Entity boomer, Block block) {

        Faction faction = Board.getInstance().getFactionAt(new FLocation(
                block.getWorld().getName(),
                FLocation.blockToChunk(block.getX()),
                FLocation.blockToChunk(block.getZ()),
                0L
        ));

        if (FactionsPlugin.getInstance().isGrace()) return false;

        boolean online = faction.hasPlayersOnline();

        if (boomer instanceof Creeper
                && ((faction.isWilderness()
                        && Conf.wildernessBlockCreepers
                        && !Conf.worldsNoWildernessProtection.contains(block.getWorld().getName()))
                        || (faction.isNormal()
                        && (online ? Conf.territoryBlockCreepers : Conf.territoryBlockCreepersWhenOffline))
                        || (faction.isWarZone() && Conf.warZoneBlockCreepers)
                        || faction.isSafeZone())) {
            return false;
        }

        if ((boomer instanceof Fireball || boomer instanceof WitherSkull || boomer instanceof Wither)
                && ((faction.isWilderness()
                        && Conf.wildernessBlockFireballs
                        && !Conf.worldsNoWildernessProtection.contains(block.getWorld().getName()))
                        || (faction.isNormal()
                        && (online ? Conf.territoryBlockFireballs : Conf.territoryBlockFireballsWhenOffline))
                        || (faction.isWarZone() && Conf.warZoneBlockFireballs)
                        || faction.isSafeZone())) {
            return false;
        }

        return (!(boomer instanceof TNTPrimed) && !(boomer instanceof ExplosiveMinecart))
                || ((!faction.isWilderness()
                || !Conf.wildernessBlockTNT
                || Conf.worldsNoWildernessProtection.contains(block.getWorld().getName()))
                && (!faction.isNormal()
                || (online ? !Conf.territoryBlockTNT : !Conf.territoryBlockTNTWhenOffline))
                && (!faction.isWarZone() || !Conf.warZoneBlockTNT)
                && (!faction.isSafeZone() || !Conf.safeZoneBlockTNT));
    }

    @SuppressWarnings("deprecation")
    private void breakNaturallyIfWeak(Block block) {

        int id = block.getType().getId();

        if (id != 0
                && (id < 7 || id > 11)
                && id != 90
                && id != 116
                && id != 119
                && id != 120
                && id != 130) {
            block.breakNaturally();
        }
    }
}
