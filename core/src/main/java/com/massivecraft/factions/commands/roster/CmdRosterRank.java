package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.message.TL;

/**
 * Created by Peyton on 3/1/2021 5:05 PM.
 */
public class CmdRosterRank extends FCommand {


    public CmdRosterRank() {

        addAlias("setrank");
        addAlias("addrank");
        addAlias("rank");

        this.requiredArgs.add("player");
        this.requiredArgs.add("role");
    }

    @Override
    public void perform(CommandContext context) {

    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ROSTER_SET_RANK;
    }
}
