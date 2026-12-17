package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.databases.Cache;
import com.massivecraft.factions.integration.essentials.EssentialsHook;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.util.SpiralTask;
import com.massivecraft.factions.message.TL;
import org.apache.commons.lang3.time.DurationFormatUtils;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

public class CmdStuck extends FCommand {

    public CmdStuck() {
        super();

        addAlias("stuck");

        this.requirements = new CommandRequirements.Builder(Permission.STUCK)
                .memberOnly()
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isStuckCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        final Player player = context.player;
        final Location sentAt = player.getLocation();
        final FLocation chunk = context.fPlayer.getLastStoodAt();
        final long delay = AtlasConfig.getInstance().getFaction().getStuckDelay();
        final int radius = AtlasConfig.getInstance().getFaction().getStuckRadius();

        Cache cache = Cache.getInstance();
        Long expiresAt = cache.getFactionStuckExpiration(player.getUniqueId());

        if (expiresAt != null) {
            long wait = expiresAt - GameTime.millis();
            String time = DurationFormatUtils.formatDuration(wait, TL.COMMAND_STUCK_TIMEFORMAT.toString(), true);
            TL.COMMAND_STUCK_EXISTS.send(context.player, new Refactor("<time>", time));
        } else {

            TaskScheduler.TaskHandle task = FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                    "stuck-teleport",
                    player,
                    delay * 20L,
                    () -> {
                        if (!Cache.getInstance().hasFactionStuck(player.getUniqueId())) return;

                        // check for world difference or radius exceeding
                        final World world = chunk.getWorld();
                        if (world.getUID() != player.getWorld().getUID() || sentAt.distance(player.getLocation()) > radius) {
                            TL.COMMAND_STUCK_OUTSIDE.send(context.player, new Refactor("<radius>", radius));
                            Cache.getInstance().clearFactionStuck(player.getUniqueId());
                            return;
                        }

                        final Board board = Board.getInstance();
                        // spiral task to find nearest wilderness chunk
                        new SpiralTask(new FLocation(context.player), radius * 2) {
                            @Override
                            public boolean work() {

                                FLocation chunk = currentFLocation();
                                Faction faction = board.getFactionAt(chunk);

                                int buffer = AtlasConfig.getInstance().getFaction().getWorldBorderBuffer() - 1;

                                if (faction.isWilderness() && !chunk.isOutsideWorldBorder(buffer)) {

                                    int cx = FLocation.chunkToBlock((int) chunk.getX());
                                    int cz = FLocation.chunkToBlock((int) chunk.getZ());
                                    int y = world.getHighestBlockYAt(cx, cz);

                                    Location tp = new Location(world, cx, y, cz);

                                    TL.COMMAND_STUCK_TELEPORT.send(context.player,
                                            new Refactor("<x>", tp.getBlockX()),
                                            new Refactor("<y>", tp.getBlockY()),
                                            new Refactor("<z>", tp.getBlockZ()));

                                    Cache.getInstance().clearFactionStuck(player.getUniqueId());

                                    if (!EssentialsHook.getInstance().handleTeleport(player, tp)) {
                                        player.teleport(tp);
                                    }

                                    this.stop();
                                    return false;
                                }
                                return true;
                            }

                            @Override
                            public void onFinish() {

                            }
                        };
                    }
            );

            long expiration = GameTime.millis() + (delay * 1000);
            cache.trackFactionStuck(player.getUniqueId(), task, expiration);
            long wait = expiration - GameTime.millis();
            String time = DurationFormatUtils.formatDuration(wait, TL.COMMAND_STUCK_TIMEFORMAT.toString(), true);
            TL.COMMAND_STUCK_START.send(context.player, new Refactor("<time>", time));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_STUCK_DESCRIPTION;
    }
}
