package com.massivecraft.factions.commands.homes;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdHomeDelete extends FCommand {

    public CmdHomeDelete() {
        addAlias("delhome");

        this.requirements = new CommandRequirements.Builder(Permission.DELHOME)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.DELHOME)
                .build();
    }


    @Override
    public void perform(CommandContext context) {

        Faction faction = context.faction;

        faction.setHome(null);

        TL.COMMAND_DELHOME_NOTIFICATION.send(context.player, new Refactor("<player>", context.player.getName()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_DELHOME_DESCRIPTION;
    }
}
