package com.massivecraft.factions.commands.tnt;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionBankAction;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.text.NumberFormat;
import java.util.Locale;

public class CmdTntWithdraw extends FCommand {

    private NumberFormat numberFormat;

    public CmdTntWithdraw() {
        super();

        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);

        addAlias("withdraw");
        addAlias("w");

        this.requiredArgs.add("amount");

        this.requirements = new CommandRequirements.Builder(Permission.VAULT)
                .withAction(PermissableAction.TNT_WITHDRAW)
                .playerOnly()
                .memberOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isTntCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        int amount = context.argAsInt(0, 0);

        if (amount <= 0) {
            TL.GENERIC_ARGS_TOOFEW.send(context.player);
            TL.message(context.player, this.getUseageTemplate(context) + " &r" + this.getUsageTranslation().toString());
            return;
        }

        if (context.faction.getTNT() < amount) {
            TL.COMMAND_VAULT_TNT_NOT_ENOUGH.send(context.player);
            return;
        }

        // addItem can return leftovers. Debit only what fit in storage slots.
        int delivered = 0;
        while (delivered < amount) {
            int batch = Math.min(amount - delivered, Material.TNT.getMaxStackSize());
            int leftover = context.player.getInventory().addItem(new ItemStack(Material.TNT, batch))
                    .values().stream().mapToInt(ItemStack::getAmount).sum();
            delivered += batch - leftover;
            if (leftover > 0) break;
        }
        if (delivered == 0) {
            TL.COMMAND_VAULT_TNT_INVENTORY_FULL.send(context.player);
            return;
        }
        context.faction.withdrawTNT(delivered);
        TL.COMMAND_VAULT_TNT_WITHDRAW.send(context.player, new Refactor("<amount>", numberFormat.format(delivered)));
        Records.getInstance().addRecord(context.faction, FactionAction.BANK, new FactionBankAction(context.player, delivered, false, FactionBankAction.Type.TNT));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_TNT_DESCRIPTION_WITHDRAW;
    }
}
