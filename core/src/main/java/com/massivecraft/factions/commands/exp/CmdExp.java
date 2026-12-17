package com.massivecraft.factions.commands.exp;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdExp extends FCommand {


    public CmdExpDeposit cmdExpDeposit = new CmdExpDeposit();
    public CmdExpWithdraw cmdExpWithdraw = new CmdExpWithdraw();
    public CmdExpBalance cmdExpBalance = new CmdExpBalance();
    public CmdExpAdd cmdExpAdd = new CmdExpAdd();
    public CmdExpRemove cmdExpRemove = new CmdExpRemove();

    public CmdExp() {
        super();

        addAlias("exp");

        this.addSubCommand(this.cmdExpDeposit);
        this.addSubCommand(this.cmdExpWithdraw);
        this.addSubCommand(this.cmdExpBalance);
        this.addSubCommand(this.cmdExpAdd);
        this.addSubCommand(this.cmdExpRemove);

        this.requirements = new CommandRequirements.Builder(Permission.VAULT).playerOnly().memberOnly().build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isExpVaultCommand()) {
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
