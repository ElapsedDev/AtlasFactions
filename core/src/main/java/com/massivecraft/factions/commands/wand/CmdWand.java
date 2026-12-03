package com.massivecraft.factions.commands.wand;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdWand extends FCommand {

    CmdWandGive cmdWandGive = new CmdWandGive();
    CmdWandClaim cmdWandClaim = new CmdWandClaim();

    public CmdWand() {

        addAlias("wand");
        addAlias("wands");

        this.addSubCommand(cmdWandClaim);
        this.addSubCommand(cmdWandGive);

        this.requirements = new CommandRequirements.Builder(Permission.BYPASS)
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
        return TL.REGION_WAND_DESCRIPTION;
    }
}
