package com.massivecraft.factions.commands.points;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdPoints extends FCommand {

    public CmdPointGive cmdPointGive = new CmdPointGive();
    public CmdPointTake cmdPointTake = new CmdPointTake();
    public CmdPointBalance cmdPointBalance = new CmdPointBalance();
    public CmdPointClear cmdPointClear = new CmdPointClear();

    public CmdPoints() {
        super();

        addAlias("points");
        addAlias("point");

        this.addSubCommand(cmdPointGive);
        this.addSubCommand(cmdPointBalance);
        this.addSubCommand(cmdPointTake);
        this.addSubCommand(cmdPointClear);

        this.requirements = new CommandRequirements.Builder(Permission.POINTS)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isPointsCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        context.commandChain.add(this);
        FCommand.getInstance().getCmdAutoHelp().execute(context);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CREDITS_DESCRIPTION;
    }
}
