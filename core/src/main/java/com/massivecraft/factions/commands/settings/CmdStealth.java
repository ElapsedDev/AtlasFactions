package com.massivecraft.factions.commands.settings;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdStealth extends FCommand {
    public CmdStealth() {
        addAlias("ninja");
        addAlias("stealth");

        this.requirements = new CommandRequirements.Builder(Permission.STEALTH)
                .memberOnly()
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
            context.fPlayer.setStealth(!context.fPlayer.isStealthEnabled());
            if (context.fPlayer.isStealthEnabled()) {
                TL.COMMAND_STEALTH_ENABLE.send(context.player);
            } else {
                TL.COMMAND_STEALTH_DISABLE.send(context.player);
            }
    }

    public TL getUsageTranslation() {
        return TL.COMMAND_STEALTH_DESCRIPTION;
    }
}
