package com.massivecraft.factions.commands.warps;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.menu.menus.FactionWarpMenu;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.util.WarmUpUtil;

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

            FactionWarp warp = context.faction.getWarp(warpName);
            if (warp == null) {
                TL.COMMAND_FWARP_INVALID_WARP.send(context.player, new Refactor("<name>", warpName));
            } else if (!warp.getPassword().isEmpty() && !warp.getPassword().equals(passwordAttempt)) {
                TL.COMMAND_FWARP_INVALID_PASSWORD.send(context.player);
            } else {
                WarmUpUtil.warp(context.fPlayer, context.faction, warpName, warp,
                        AtlasConfig.getInstance().getFaction().getFactionWarpWarmup());
            }
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_FWARP_DESCRIPTION;
    }
}
