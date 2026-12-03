package com.massivecraft.factions.commands.admin;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdBypass extends FCommand {

    public CmdBypass() {
        super();
        addAlias("bypass");

        this.optionalArgs.put("on/off", "flip");

        this.requirements = new CommandRequirements.Builder(Permission.BYPASS)
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        context.fPlayer.setIsAdminBypassing(context.argAsBool(0, !context.fPlayer.isAdminBypassing()));

        if (context.fPlayer.isAdminBypassing()) {
            TL.COMMAND_BYPASS_ENABLE.send(context.player);
            TL.COMMAND_BYPASS_ENABLELOG.print(new Refactor("<player>", context.fPlayer.getName()));
        } else {
            TL.COMMAND_BYPASS_DISABLE.send(context.player);
            TL.COMMAND_BYPASS_DISABLELOG.print(new Refactor("<player>", context.player.getName()));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_BYPASS_DESCRIPTION;
    }
}
