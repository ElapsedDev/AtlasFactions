package com.massivecraft.factions.commands.tnt;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdTnt extends FCommand {


    public CmdTntDeposit cmdTntDeposit = new CmdTntDeposit();
    public CmdTntWithdraw cmdTntWithdraw = new CmdTntWithdraw();
    public CmdTntFill cmdTntFill = new CmdTntFill();
    public CmdTntBalance cmdTntBalance = new CmdTntBalance();
    public CmdTntMenu cmdTntMenu = new CmdTntMenu();
    public CmdTntAdd cmdTntAdd = new CmdTntAdd();
    public CmdTntRemove cmdTntRemove = new CmdTntRemove();

    public CmdTnt() {
        super();

        addAlias("tnt");

        this.addSubCommand(this.cmdTntDeposit);
        this.addSubCommand(this.cmdTntWithdraw);
        this.addSubCommand(this.cmdTntFill);
        this.addSubCommand(this.cmdTntBalance);
        this.addSubCommand(this.cmdTntMenu);
        this.addSubCommand(this.cmdTntAdd);
        this.addSubCommand(this.cmdTntRemove);

        this.requirements = new CommandRequirements.Builder(Permission.TNTFILL).playerOnly().memberOnly().build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isTntCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        context.commandChain.add(this);
        FCommand.getInstance().getCmdAutoHelp().execute(context);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_DESCRIPTION;
    }

}
