package com.massivecraft.factions.commands.warps;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.FactionWarpMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.WarmUpUtil;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class CmdFWarp extends FCommand {

    public CmdFWarp() {
        super();
        addAlias("warp");
        addAlias("warps");
        this.optionalArgs.put("warp", "warp");
        this.optionalArgs.put("password", "password");

        this.requirements = new CommandRequirements.Builder(Permission.WARP)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.WARP)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isWarpCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        if (context.args.size() == 0) {
            new FactionWarpMenu(context.player).displayMenu();
        } else if (context.args.size() > 2) {
            TL.COMMAND_FWARP_COMMANDFORMAT.send(context.player);
        } else {
            String warpName = context.argAsString(0);
            String passwordAttempt = context.argAsString(1);

            if (context.faction.isWarp(context.argAsString(0))) {

                // Check if requires password and if so, check if valid. CASE SENSITIVE
                if (context.faction.hasWarpPassword(warpName) && !context.faction.isWarpPassword(warpName, passwordAttempt)) {
                    TL.COMMAND_FWARP_INVALID_PASSWORD.send(context.player);
                    return;
                }

                final FPlayer fPlayer = context.fPlayer;
                final UUID uuid = context.player.getUniqueId();
                context.doWarmUp(WarmUpUtil.Warmup.WARP, TL.WARMUPS_NOTIFY_TELEPORT, warpName, () -> {
                        Player player = Bukkit.getPlayer(uuid);
                        if (player != null) {
                            player.teleport(fPlayer.getFaction().getWarp(warpName).getLocation());
                            TL.COMMAND_FWARP_WARPED.send(fPlayer, new Refactor("<name>", warpName));
                        }
                }, AtlasConfig.getInstance().getFaction().getFactionWarpWarmup());
            } else {
                TL.COMMAND_FWARP_INVALID_WARP.send(context.player, new Refactor("<name>", warpName));
            }
        }
    }


    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_FWARP_DESCRIPTION;
    }
}
