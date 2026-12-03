package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdInviteList extends FCommand {


    public CmdInviteList() {
        super();
        addAlias("list");

        this.requirements = new CommandRequirements.Builder(Permission.LIST)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_INVITE_LIST_DESCRIPTION;
    }
}