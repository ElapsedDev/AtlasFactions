package com.massivecraft.factions.commands.bank;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdBank extends FCommand {


    public CmdBankDeposit cmdBankDeposit = new CmdBankDeposit();
    public CmdBankWithdraw cmdBankWithdraw = new CmdBankWithdraw();
    public CmdBankBalance cmdBankBalance = new CmdBankBalance();
    public CmdBankAdd cmdBankAdd = new CmdBankAdd();
    public CmdBankRemove cmdBankRemove = new CmdBankRemove();

    public CmdBank() {
        super();

        addAlias("money");
        addAlias("bank");

        this.addSubCommand(this.cmdBankDeposit);
        this.addSubCommand(this.cmdBankWithdraw);
        this.addSubCommand(this.cmdBankBalance);
        this.addSubCommand(this.cmdBankAdd);
        this.addSubCommand(this.cmdBankRemove);

        this.requirements = new CommandRequirements.Builder(Permission.BANK)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isMoneyVaultCommand()) {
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
