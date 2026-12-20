package com.massivecraft.factions.listeners;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.coordination.FactionNotices;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.FactionPhase;
import com.massivecraft.factions.structure.RaidTimer;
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

    @EventHandler(ignoreCancelled = true)
    public void onRaidTimerExplode(EntityExplodeEvent event) {

        Entity entity = event.getEntity();
        if (event.isCancelled()) return;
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

        String sourceFactionId = tntOrigins.get(entity.getUniqueId());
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

        if (!insideBaseRegion) return;

        RaidSettings raidSettings = config.getRaid();
        if (raidee.isRaidTimerActive()) {
            if (!RaidTimer.forPair(raidSettings, raider, raidee, GameTime.millis()).isPresent()) {
                event.setCancelled(true);
            }
            return;
        }
        if (raidee.isSystemFaction() || raider.isSystemFaction() || raider.isCurrentlyRaiding()) return;
        if (!raidSettings.isEnabled() || raidSettings.getDefaultPhase() <= 0) return;

        if (GameTime.millis() - raidee.getPreviousRaid() <= raidSettings.getCooldown()) {
            event.setCancelled(true);
        }
    }

    // Other protection listeners can still deny an explosion after the raid checks.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRaidTimerHit(EntityExplodeEvent event) {
        if (!(event.getEntity() instanceof TNTPrimed)) return;
        String origin = tntOrigins.remove(event.getEntity().getUniqueId());
        if (origin == null || event.isCancelled()) return;
        FLocation location = toFactionLocation(event.getLocation());
        if (location == null) return;
        Faction raidee = Board.getInstance().getFactionAt(location);
        Faction raider = Factions.getInstance().getFactionById(origin);
        if (raidee.isSystemFaction() || raider.isSystemFaction() || raider == raidee
                || !raidee.isInsideBaseRegion(location)) return;

        RaidSettings raidSettings = AtlasConfig.getInstance().getRaid();
        if (!raidSettings.isEnabled()) return;
        synchronized (Factions.getInstance()) {
            if (raidee.isRaidTimerActive()) {
                if (RaidTimer.forPair(raidSettings, raider, raidee, GameTime.millis()).isPresent()) {
                    raidee.resetRaidTimerStart();
                    recordRaidHit(raider, raidee, (TNTPrimed) event.getEntity());
                }
                return;
            }
        }
        int defaultPhase = raidSettings.getDefaultPhase();
        if (defaultPhase <= 0 || raider.isCurrentlyRaiding()) return;
        boolean opened;
        if (raidee instanceof MemoryFaction) {
            opened = ((MemoryFaction) raidee).tryStartRaidTimer(raider);
        } else {
            raidee.startRaidTimer(raider);
            opened = raider.getRaiding() == raidee;
        }
        if (raider.getRaiding() != raidee) return;
        recordRaidHit(raider, raidee, (TNTPrimed) event.getEntity());
        if (!opened) return;
        FactionNotices.raidStarted(raidee);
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

    private void recordRaidHit(Faction raider, Faction defender, TNTPrimed tnt) {
        Entity source = tnt.getSource();
        FPlayer member = source instanceof Player ? FPlayers.getInstance().getByPlayer((Player) source) : null;
        boolean attributed = member != null && member.getFaction() == raider;
        RaidSettings settings = AtlasConfig.getInstance().getRaid();
        if (settings.isReportsEnabled() && defender instanceof MemoryFaction) {
            ((MemoryFaction) defender).getRaidReports().hit(raider, defender,
                    attributed ? source.getUniqueId() : null, GameTime.millis(), settings.getParticipantLimit());
        }
        if (attributed) {
            MemberActivity.record(raider, member.getId(), member.isAlt(), ActivityMetric.RAID_HITS, 1);
            Progression.record(raider, member, ProgressSource.RAID_HITS, 1);
        }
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
