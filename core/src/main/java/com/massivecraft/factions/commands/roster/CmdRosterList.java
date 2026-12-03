package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.RosterMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdRosterList extends FCommand {

    public CmdRosterList() {
        super();

        addAlias("list");

        this.requirements = new CommandRequirements.Builder(Permission.ROSTER)
                .withAction(PermissableAction.ROSTER)
                .memberOnly()
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        new RosterMenu(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ROSTER_LIST_DESCRIPTION;
    }
}
