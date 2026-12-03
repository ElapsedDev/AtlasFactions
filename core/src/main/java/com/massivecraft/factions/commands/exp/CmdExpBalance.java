package com.massivecraft.factions.commands.exp;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

import java.text.NumberFormat;
import java.util.Locale;

public class CmdExpBalance extends FCommand {

    private NumberFormat numberFormat;

    public CmdExpBalance() {
        super();

        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);

        addAlias("balance");
        addAlias("bal");
        addAlias("b");

        this.optionalArgs.put("faction", "");

        this.requirements = new CommandRequirements.Builder(Permission.VAULT)
                .memberOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isExpVaultCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        TL.COMMAND_VAULT_EXP_BALANCE.send(context.player, new Refactor("<amount>", numberFormat.format(context.faction.getExp())));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_EXP_DESCRIPTION_BALANCE;
    }
}
