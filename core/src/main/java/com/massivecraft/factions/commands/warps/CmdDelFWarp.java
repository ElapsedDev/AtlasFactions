package com.massivecraft.factions.commands.warps;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdDelFWarp extends FCommand {

    public CmdDelFWarp() {
        super();
        addAlias("delwarp");
        addAlias("dw");
        addAlias("deletewarp");
        this.requiredArgs.add("warp");

        this.requirements = new CommandRequirements.Builder(Permission.SETWARP)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isWarpCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        String warp = context.argAsString(0);
        if (context.faction.isWarp(warp)) {
            context.faction.removeWarp(warp);
            TL.COMMAND_DELFWARP_DELETED.send(context.player, new Refactor("<warp>", warp));
        } else {
            TL.COMMAND_DELFWARP_INVALID.send(context.player, new Refactor("<warp>", warp));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_DELFWARP_DESCRIPTION;
    }
}
