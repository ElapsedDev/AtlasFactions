package com.massivecraft.factions.commands.settings;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CmdSeeChunk extends FCommand {

    private final Set<UUID> activePlayers = ConcurrentHashMap.newKeySet();

    @Getter(AccessLevel.PACKAGE)
    private volatile long interval;

    @Getter(AccessLevel.PACKAGE)
    private volatile boolean enabled;

    @Getter(AccessLevel.PACKAGE)
    private volatile TaskScheduler.TaskHandle task;

    public CmdSeeChunk() {
        super();
        addAlias("seechunk");
        addAlias("sc");

        FactionSettings settings = AtlasConfig.getInstance().getFaction();
        interval = Math.max(1L, settings.getSeeChunkIntervalTicks());
        enabled = settings.isSeeChunkEnabled();

        this.requirements = new CommandRequirements.Builder(Permission.SEECHUNK)
                .playerOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        if (!enabled) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        UUID playerId = context.player.getUniqueId();

        if (activePlayers.remove(playerId)) {
            TL.COMMAND_SEECHUNK_DISABLED.send(context.player);
        } else {
            activePlayers.add(playerId);
            TL.COMMAND_SEECHUNK_ENABLED.send(context.player);
            manageTask();
        }
    }

    private synchronized void manageTask() {
        if (task != null && !task.isCancelled()) {
            if (activePlayers.isEmpty()) stopTask();
        } else {
            startTask();
        }
    }

    private synchronized void startTask() {
        if (!enabled || activePlayers.isEmpty()) return;

        task = FactionsPlugin.getInstance().getTaskScheduler().runGlobalRepeating(
                "see-chunk-packets",
                0L,
                Math.max(1L, interval),
                () -> {
                    for (UUID playerId : activePlayers) {
                        Player player = Bukkit.getPlayer(playerId);

                        if (player == null) {
                            activePlayers.remove(playerId);
                            continue;
                        }

                        FactionsPlugin.getInstance().getTaskScheduler().runForEntity(
                                "see-chunk-player-" + player.getUniqueId(),
                                player,
                                () -> {
                                    if (!player.isOnline() || !activePlayers.contains(playerId)) return;
                                    showBorders(player);
                                }
                        );
                    }

                    manageTask();
                }
        );
    }

    public synchronized void reconfigure(boolean enabled, long interval) {
        long nextInterval = Math.max(1L, interval);
        boolean intervalChanged = this.interval != nextInterval;

        this.interval = nextInterval;
        this.enabled = enabled;

        if (!enabled) {
            stopTask();
            clearAll();
            return;
        }

        if (task == null || task.isCancelled()) {
            startTask();
            return;
        }

        if (intervalChanged) {
            stopTask();
            startTask();
        }
    }

    public synchronized void shutdown() {
        stopTask();
        clearAll();
    }

    public synchronized void removePlayer(UUID playerId) {
        if (playerId == null) return;

        activePlayers.remove(playerId);
        if (activePlayers.isEmpty()) stopTask();
    }

    public void clearAll() {
        activePlayers.clear();
    }

    boolean isActive(UUID playerId) {
        return activePlayers.contains(playerId);
    }

    int getActivePlayerCount() {
        return activePlayers.size();
    }

    void enable(UUID playerId) {
        if (playerId == null) return;

        activePlayers.add(playerId);
        manageTask();
    }

    private void stopTask() {
        if (task != null) task.cancel();
        task = null;
    }

    private void showBorders(Player me) {
        World world = me.getWorld();
        FLocation flocation = new FLocation(me);

        int teamColor = 0;

        if (Board.getInstance().getFactionAt(new FLocation(me.getLocation())).isWilderness()) {
            teamColor = 0;
        } else if (Board.getInstance().getFactionAt(new FLocation(me.getLocation())).isSystemFaction()) {
            teamColor = 1;
        } else {

            FPlayer fPlayer = FPlayers.getInstance().getByPlayer(me);

            switch (fPlayer.getRelationToLocation()) {
                case MEMBER:

                    if (fPlayer.getFaction().isInsideBaseRegion(new FLocation(me.getLocation()))) {
                        teamColor = 4;
                        break;
                    }

                    teamColor = 5;
                    break;
                case NEUTRAL:
                    teamColor = 0;
                    break;
                case ENEMY:
                    teamColor = 14;
                    break;
                case ALLY:
                    teamColor = 10;
                    break;
                case TRUCE:
                    teamColor = 3;
                    break;
                default:
                    teamColor = 0;
            }
        }

        int chunkX = (int) flocation.getX();
        int chunkZ = (int) flocation.getZ();
        int centerY = me.getLocation().getBlockY();
        int color = teamColor;
        Material pillarMaterial = Compatibility.get().resolveMaterial("WHITE_WOOL", color);

        AsyncExecutor.runPacket("see-chunk-" + me.getUniqueId(), () -> {
            showPillar(me, world, chunkX * 16, chunkZ * 16, centerY, color, pillarMaterial);
            showPillar(me, world, chunkX * 16 + 15, chunkZ * 16, centerY, color, pillarMaterial);
            showPillar(me, world, chunkX * 16, chunkZ * 16 + 15, centerY, color, pillarMaterial);
            showPillar(me, world, chunkX * 16 + 15, chunkZ * 16 + 15, centerY, color, pillarMaterial);
        });
    }

    private void showPillar(Player player, World world, int blockX, int blockZ, int centerY,
                            int color, Material material) {
        for (int blockY = Math.max(0, centerY - 30); blockY < centerY + 30; blockY++) {

            Location loc = new Location(world, blockX, blockY, blockZ);
            player.sendBlockChange(
                    loc,
                    material,
                    (byte) color
            );
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SEECHUNK_DESCRIPTION;
    }

}
