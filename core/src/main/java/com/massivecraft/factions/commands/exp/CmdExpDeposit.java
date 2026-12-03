package com.massivecraft.factions.commands.exp;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionBankAction;
import com.massivecraft.factions.util.EXPUtility;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

import java.text.NumberFormat;
import java.util.Locale;

public class CmdExpDeposit extends FCommand {

    private NumberFormat numberFormat;

    public CmdExpDeposit() {
        super();

        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);

        addAlias("deposit");
        addAlias("d");

        this.requiredArgs.add("amount");

        this.requirements = new CommandRequirements.Builder(Permission.VAULT)
                .playerOnly()
                .memberOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isExpVaultCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        int amount = context.argAsInt(0, 0);

        if (amount <= 0) {
            TL.GENERIC_ARGS_TOOFEW.send(context.player);
            TL.message(context.player, this.getUseageTemplate(context) + " &r" + this.getUsageTranslation().toString());
            return;
        }

        if (EXPUtility.getTotalExperience(context.player) < amount) {
            TL.COMMAND_VAULT_MONEY_NOT_ENOUGH.send(context.player);
            return;
        }

        EXPUtility.removeEXP(amount, context.player);
        context.faction.depositExp(amount);
        TL.COMMAND_VAULT_EXP_DEPOSIT.send(context.player, new Refactor("<amount>",numberFormat.format(amount)));
        Records.getInstance().addRecord(context.faction, FactionAction.BANK, new FactionBankAction(context.player, amount, true, FactionBankAction.Type.EXP));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_EXP_DESCRIPTION_DEPOSIT;
    }
}
