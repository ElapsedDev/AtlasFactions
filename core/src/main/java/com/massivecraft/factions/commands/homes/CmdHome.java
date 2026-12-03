package com.massivecraft.factions.commands.homes;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.*;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.integration.essentials.EssentialsHook;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.WarmUpUtil;
import com.massivecraft.factions.util.SmokeUtil;
import com.massivecraft.factions.message.TL;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;


public class CmdHome extends FCommand {

    public CmdHome() {
        super();
        addAlias("home");

        this.requirements = new CommandRequirements.Builder(Permission.HOME)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.HOME)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        // TODO: Hide this command on help also.

        if (!AtlasConfig.getInstance().getFaction().isFactionHomesCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        if (!Conf.homesTeleportCommandEnabled) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        if (!context.faction.hasHome()) {
            TL.COMMAND_HOME_NOHOME.send(context.player);
            if (context.fPlayer.getRole().value < Role.MODERATOR.value) {
                TL.GENERIC_ASKYOURLEADER.send(context.player);
            } else {
                TL.GENERIC_YOUSHOULD.send(context.player);
            }
            TL.message(context.player, FCommand.getInstance().getUseageTemplate(context));
            return;
        }

        if (!Conf.homesTeleportAllowedFromEnemyTerritory && context.fPlayer.isInEnemyTerritory()) {
            TL.COMMAND_HOME_INENEMY.send(context.player);
            return;
        }

        if (!Conf.homesTeleportAllowedFromDifferentWorld && context.player.getWorld().getUID() != context.faction.getHome().getWorld().getUID()) {
            TL.COMMAND_HOME_WRONGWORLD.send(context.player);
            return;
        }

        Faction faction = Board.getInstance().getFactionAt(new FLocation(context.player.getLocation()));
        final Location loc = context.player.getLocation().clone();

        // if player is not in a safe zone or their own faction territory, only allow teleport if no enemies are nearby
        if (Conf.homesTeleportAllowedEnemyDistance > 0 &&
                !faction.isSafeZone() &&
                (!context.fPlayer.isInOwnTerritory() || !Conf.homesTeleportIgnoreEnemiesIfInOwnTerritory) &&
                (!Conf.homesTeleportIgnoreEnemiesIfInNoClaimingWorld || !Conf.worldsNoClaiming.contains(context.fPlayer.getPlayer().getWorld().getName()))
        ) {
            World w = loc.getWorld();
            double x = loc.getX();
            double y = loc.getY();
            double z = loc.getZ();

            for (Player p : context.player.getServer().getOnlinePlayers()) {
                if (p == null || !p.isOnline() || p.isDead() || p == context.player || p.getWorld() != w) {
                    continue;
                }

                FPlayer fp = FPlayers.getInstance().getByPlayer(p);
                if (context.fPlayer.getRelationTo(fp) != Relation.ENEMY || fp.isVanished()) {
                    continue;
                }

                Location l = p.getLocation();
                double dx = Math.abs(x - l.getX());
                double dy = Math.abs(y - l.getY());
                double dz = Math.abs(z - l.getZ());
                double max = Conf.homesTeleportAllowedEnemyDistance;

                // box-shaped distance check
                if (dx > max || dy > max || dz > max) {
                    continue;
                }

                TL.COMMAND_HOME_ENEMYNEAR.send(context.player, new Refactor("<radius>", Conf.homesTeleportAllowedEnemyDistance));
                return;
            }
        }

        // if Essentials teleport handling is enabled and available, pass the teleport off to it (for delay and cooldown)
        if (EssentialsHook.getInstance().handleTeleport(context.player, context.faction.getHome())) {
            return;
        }

        context.doWarmUp(WarmUpUtil.Warmup.HOME, TL.WARMUPS_NOTIFY_TELEPORT, "Home", () -> {
            // Create a smoke effect
            if (Conf.homesTeleportCommandSmokeEffectEnabled) {
                List<Location> smokeLocations = new ArrayList<>();
                smokeLocations.add(loc);
                smokeLocations.add(loc.add(0, 1, 0));
                smokeLocations.add(context.faction.getHome());
                smokeLocations.add(context.faction.getHome().clone().add(0, 1, 0));
                SmokeUtil.spawnCloudRandom(smokeLocations, Conf.homesTeleportCommandSmokeEffectThickness);
            }
            context.player.teleport(context.faction.getHome());
        }, AtlasConfig.getInstance().getFaction().getFactionHomeWarmup());
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_HOME_DESCRIPTION;
    }

}
