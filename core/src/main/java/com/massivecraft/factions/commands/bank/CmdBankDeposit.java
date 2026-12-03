package com.massivecraft.factions.commands.bank;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionBankAction;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

import java.text.NumberFormat;
import java.util.Locale;

public class CmdBankDeposit extends FCommand {

    private NumberFormat numberFormat;

    public CmdBankDeposit() {
        super();

        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);

        addAlias("deposit");
        addAlias("d");

        this.requiredArgs.add("amount");

        this.requirements = new CommandRequirements.Builder(Permission.BANK)
                .withAction(PermissableAction.BANK_DEPOSIT)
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

        double amount = "all".equalsIgnoreCase(context.argAsString(0))
                ? EconomyHook.getInstance().getBalance(context.player) : context.argAsInt(0, 0);

        if (!Double.isFinite(amount) || amount <= 0) {
            TL.GENERIC_ARGS_TOOFEW.send(context.player);
            TL.message(context.player, this.getUseageTemplate(context) + " &r" + this.getUsageTranslation().toString());
            return;
        }

        if (!EconomyHook.getInstance().hasAtLeast(context.fPlayer, amount)) {
            TL.COMMAND_VAULT_MONEY_NOT_ENOUGH.send(context.player);
            return;
        }

        if (!FactionBankTransfers.deposit(context.faction, context.player, amount, EconomyHook.getInstance())) {
            TL.COMMAND_VAULT_MONEY_FAILED.send(context.player);
            return;
        }
        TL.COMMAND_VAULT_MONEY_DEPOSIT.send(context.player, new Refactor("<amount>", numberFormat.format(amount)));
        Records.getInstance().addRecord(context.faction, FactionAction.BANK, new FactionBankAction(context.player, amount, true, FactionBankAction.Type.MONEY));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_MONEY_DESCRIPTION_DEPOSIT;
    }
}
