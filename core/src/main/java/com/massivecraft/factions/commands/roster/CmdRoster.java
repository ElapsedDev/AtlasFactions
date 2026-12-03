package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdRoster extends FCommand {

    // Roster Add
    CmdRosterAdd cmdRosterAdd = new CmdRosterAdd();
    CmdRosterRemove cmdRosterRemove = new CmdRosterRemove();
    CmdRosterList cmdRosterList = new CmdRosterList();

    public CmdRoster() {
        super();

        addAlias("roster");
        addAlias("rosters");

        this.addSubCommand(cmdRosterAdd);
        this.addSubCommand(cmdRosterRemove);
        this.addSubCommand(cmdRosterList);

        this.requirements = new CommandRequirements.Builder(Permission.ROSTER)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.ROSTER)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        context.commandChain.add(this);
        FCommand.getInstance().getCmdAutoHelp().execute(context);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ROSTER_DESCRIPTION;
    }
}
