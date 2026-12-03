package com.massivecraft.factions.commands.strikes;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdStrikes extends FCommand {



    public CmdStrikesGive cmdStrikesGive = new CmdStrikesGive();
    public CmdStrikesInfo cmdStrikesInfo = new CmdStrikesInfo();

    public CmdStrikes() {
        super();

        addAlias("strikes");
        addAlias("strike");

        this.addSubCommand(cmdStrikesGive);
        this.addSubCommand(cmdStrikesInfo);

        this.requirements = new CommandRequirements.Builder(Permission.STRIKES)
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        context.commandChain.add(this);
        FCommand.getInstance().getCmdAutoHelp().execute(context);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_STRIKES_DESCRIPTION;
    }

}