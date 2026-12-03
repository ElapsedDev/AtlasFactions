package com.massivecraft.factions.commands.admin;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.RaidControlMenu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdRaidControl extends FCommand {

    public CmdRaidControl() {
        super();

        addAlias("rcontrol");
        addAlias("raidcontrol");

        this.requirements = new CommandRequirements.Builder(Permission.BYPASS)
                .playerOnly()
                .build();
    }


    @Override
    public void perform(CommandContext context) {

        new RaidControlMenu(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RAIDCONTROL_DESCRIPTION;
    }
}
