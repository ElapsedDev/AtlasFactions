package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.integration.combat.CombatHook;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class FlyControl implements Runnable {

    private static final Set<UUID> CURRENTLY_FLYING = ConcurrentHashMap.newKeySet();

    @Override
    public void run() {
        TaskSettings settings = TaskSettings.capture();

        if (!settings.flyEnabled) return;

        TaskScheduler scheduler = FactionsPlugin.getInstance().getTaskScheduler();

        for (Player player : Bukkit.getOnlinePlayers()) {
            scheduler.runForEntity(
                    "fly-control-" + player.getUniqueId(),
                    player,
                    () -> update(player, settings)
            );
        }
    }

    private void update(Player player, TaskSettings settings) {

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

        if (fPlayer.checkIfNearbyEnemies()) {
            disableFly(fPlayer);
            return;
        }

        if (canFly(fPlayer, true, settings) && !settings.sotw) {

            if (CombatHook.getInstance().inCombat(player)) {
                disableFly(fPlayer);
            }
            return;
        }

        disableFly(fPlayer);
    }

    public static void enableFly(FPlayer player) {

        if (!AtlasConfig.getInstance().getFly().isEnabled()) return;

        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !CURRENTLY_FLYING.add(bukkitPlayer.getUniqueId())) return;

        try {
            player.setFlying(true);
        } catch (RuntimeException | Error failure) {
            CURRENTLY_FLYING.remove(bukkitPlayer.getUniqueId());
            throw failure;
        }
    }

    public static void disableFly(FPlayer player) {
        if (player == null || player.getId() == null) return;

        UUID playerId;

        try {
            playerId = UUID.fromString(player.getId());
        } catch (IllegalArgumentException exception) {
            return;
        }

        if (!CURRENTLY_FLYING.remove(playerId)) return;

        player.setFlying(false);
    }

    private static void clearPlayer(UUID playerId) {
        if (playerId != null) CURRENTLY_FLYING.remove(playerId);
    }

    public static void disableAll(TaskScheduler scheduler) {
        disableAll(scheduler, false);
    }

    public static void shutdown(TaskScheduler scheduler) {
        disableAll(scheduler, true);
    }

    private static void disableAll(TaskScheduler scheduler, boolean waitForCompletion) {
        Set<UUID> trackedPlayers = new HashSet<>(CURRENTLY_FLYING);
        CountDownLatch completion = new CountDownLatch(trackedPlayers.size());

        for (UUID playerId : trackedPlayers) {
            Player player = Bukkit.getPlayer(playerId);

            if (player == null) {
                clearPlayer(playerId);
                completion.countDown();
                continue;
            }

            Runnable disable = () -> {
                try {
                    disableFly(FPlayers.getInstance().getByPlayer(player));
                } catch (RuntimeException exception) {
                    FactionsPlugin.getInstance().getLogger().log(
                            Level.WARNING,
                            "Failed to restore flight state for " + player.getName() + ".",
                            exception
                    );
                } finally {
                    completion.countDown();
                }
            };

            try {
                if (scheduler.isOwnedByCurrentThread(player)) {
                    disable.run();
                } else {
                    scheduler.runForEntity("fly-disable-" + playerId, player, disable);
                }
            } catch (RuntimeException exception) {
                clearPlayer(playerId);
                completion.countDown();
            }
        }

        if (waitForCompletion && completion.getCount() > 0L) {
            try {
                if (!completion.await(1L, TimeUnit.SECONDS)) {
                    FactionsPlugin.getInstance().getLogger().warning(
                            "Timed out waiting for " + completion.getCount()
                                    + " player flight cleanup task(s)."
                    );
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        if (waitForCompletion) clearAll();
    }

    public static void clearAll() {
        CURRENTLY_FLYING.clear();
    }

    static boolean isTracked(UUID playerId) {
        return CURRENTLY_FLYING.contains(playerId);
    }

    public static boolean canFly(FPlayer fPlayer, boolean silent) {
        return canFly(fPlayer, silent, TaskSettings.capture());
    }

    private static boolean canFly(FPlayer fPlayer, boolean silent, TaskSettings settings) {

        if (!settings.flyEnabled) return false;

        Player player = fPlayer.getPlayer();
        FLocation fLocation = new FLocation(player.getLocation());
        Faction faction = Board.getInstance().getFactionAt(fLocation);

        if (fPlayer.isAdminBypassing() || player.isOp()) return true;

        if (settings.isNoClaimingWorld(player.getWorld().getName())) return false;

        // Not the same faction
        if (!faction.getId().equals(fPlayer.getFaction().getId()) || faction.isSystemFaction()) {

            if (faction.isWilderness() && !Permission.FLY_WILDERNESS.has(player)) {
                if (!silent) {
                    TL.COMMAND_FLY_NO_ACCESS.send(player, new Refactor("<faction>", faction.getTag(fPlayer)));
                }
                return false;
            }

            if (faction.isSafeZone() && !Permission.FLY_SAFEZONE.has(player)) {
                if (!silent) {
                    TL.COMMAND_FLY_NO_ACCESS.send(player, new Refactor("<faction>", faction.getTag(fPlayer)));
                }
                return false;
            }

            if (faction.isWarZone() && !Permission.FLY_WARZONE.has(player)) {
                if (!silent) {
                    TL.COMMAND_FLY_NO_ACCESS.send(player, new Refactor("<faction>", faction.getTag(fPlayer)));
                }
                return false;
            }

            Access access = faction.getAccess(fPlayer, PermissableAction.FLY);
            Relation relation = faction.getRelationTo(fPlayer.getFaction());

            if (relation == Relation.ENEMY && access == Access.DENY && !Permission.FLY_ENEMY.has(player)) {
                if (!silent) {
                    TL.COMMAND_FLY_NO_ACCESS.send(player, new Refactor("<faction>", faction.getTag(fPlayer)));
                }
                return false;
            }

            if (relation == Relation.ALLY && access == Access.DENY && !Permission.FLY_ALLY.has(player)) {
                if (!silent) {
                    TL.COMMAND_FLY_NO_ACCESS.send(player, new Refactor("<faction>", faction.getTag(fPlayer)));
                }
                return false;
            }

            if (relation == Relation.TRUCE && access == Access.DENY && !Permission.FLY_TRUCE.has(player)) {
                if (!silent) {
                    TL.COMMAND_FLY_NO_ACCESS.send(player, new Refactor("<faction>", faction.getTag(fPlayer)));
                }
                return false;
            }

            if (relation == Relation.NEUTRAL
                    && access == Access.DENY
                    && !Permission.FLY_NEUTRAL.has(player)
                    && !faction.isSystemFaction()) {
                if (!silent) {
                    TL.COMMAND_FLY_NO_ACCESS.send(player, new Refactor("<faction>", faction.getTag(fPlayer)));
                }
                return false;
            }

            if (!Permission.FLY_FLY.has(player) && access == Access.DENY) {
                if (!silent) {
                    TL.COMMAND_FLY_NO_ACCESS.send(player, new Refactor("<faction>", faction.getTag(fPlayer)));
                }
                return false;
            }

            if (!silent) TL.COMMAND_FLY_CHANGE.send(player, new Refactor("<status>", "&aenabled"));
            return true;
        }

        Access access = faction.getAccess(fPlayer, PermissableAction.FLY);

        // They are flying
        if (CURRENTLY_FLYING.contains(player.getUniqueId())) {
            return access == Access.ALLOW;
        }

        if (faction.getId().equals(fPlayer.getFaction().getId()) && access == Access.ALLOW) {
            if (!silent) TL.COMMAND_FLY_CHANGE.send(player, new Refactor("<status>", "&aenabled"));
            return true;
        }

        if (!silent) TL.COMMAND_FLY_NO_ACCESS.send(player, new Refactor("<faction>", faction.getTag(fPlayer)));
        return false;
    }

    private static final class TaskSettings {

        private final boolean flyEnabled;
        private final boolean sotw;
        private final boolean denyFlightInNoClaimingWorld;
        private final Set<String> noClaimingWorlds;

        private TaskSettings(boolean flyEnabled, boolean sotw,
                             boolean denyFlightInNoClaimingWorld,
                             Set<String> noClaimingWorlds) {
            this.flyEnabled = flyEnabled;
            this.sotw = sotw;
            this.denyFlightInNoClaimingWorld = denyFlightInNoClaimingWorld;
            this.noClaimingWorlds = noClaimingWorlds;
        }

        private static TaskSettings capture() {
            AtlasConfig configuration = AtlasConfig.getInstance();

            return new TaskSettings(
                    configuration.getFly().isEnabled(),
                    configuration.getFaction().isSotw(),
                    Conf.denyFlightIfInNoClaimingWorld,
                    new HashSet<>(Conf.worldsNoClaiming)
            );
        }

        private boolean isNoClaimingWorld(String worldName) {
            if (!denyFlightInNoClaimingWorld || noClaimingWorlds.isEmpty()) return false;

            for (String configuredWorld : noClaimingWorlds) {
                if (configuredWorld.equalsIgnoreCase(worldName)) return true;
            }

            return false;
        }
    }

}
