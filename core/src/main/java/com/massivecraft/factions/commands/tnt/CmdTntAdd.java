package com.massivecraft.factions.commands.tnt;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Created by Peyton on 3/1/2021 3:28 PM.
 */

public class CmdTntAdd extends FCommand {

    private NumberFormat numberFormat;

    public CmdTntAdd() {
        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);

        addAlias("add");
        addAlias("a");

        this.requiredArgs.add("faction");
        this.requiredArgs.add("amount");

        this.requirements = new CommandRequirements.Builder(Permission.TNT_ADMIN)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isTntCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        Faction faction = context.argAsFaction(0);
        int amount = context.argAsInt(1, 0);

        if (amount <= 0) {
            TL.GENERIC_ARGS_TOOFEW.send(context.player);
            TL.message(context.player, this.getUseageTemplate(context) + " &r" + this.getUsageTranslation().toString());
            return;
        }

        faction.depositTNT(amount);
        TL.COMMAND_VAULT_TNT_DEPOSIT.send(context.player, new Refactor("<amount>", numberFormat.format(context.argAsInt(1, 0))));

    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_TNT_DESCRIPTION_DEPOSIT;
    }
}
