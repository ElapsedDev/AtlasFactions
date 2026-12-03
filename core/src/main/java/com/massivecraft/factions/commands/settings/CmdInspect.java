package com.massivecraft.factions.commands.settings;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdInspect extends FCommand {
    public CmdInspect() {
        super();
        addAlias("inspect");
        addAlias("ins");

        this.requirements = new CommandRequirements.Builder(Permission.INSPECT)
                .playerOnly()
                .memberOnly()
                .build();
    }


    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isInspectCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        if (context.fPlayer.isInspectMode()) {
            context.fPlayer.setInspectMode(false);
            TL.COMMAND_INSPECT_DISABLED_MSG.send(context.player);
        } else {
            context.fPlayer.setInspectMode(true);
            TL.COMMAND_INSPECT_ENABLED.send(context.player);
        }

    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_INSPECT_DESCRIPTION;
    }
}
