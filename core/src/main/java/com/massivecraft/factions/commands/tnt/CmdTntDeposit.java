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
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.text.NumberFormat;
import java.util.Locale;

public class CmdTntDeposit extends FCommand {

    public CmdTntDeposit() {
        super();

        addAlias("deposit");
        addAlias("d");

        this.requiredArgs.add("amount");

        this.requirements = new CommandRequirements.Builder(Permission.TNTFILL)
                .withAction(PermissableAction.TNT_DEPOSIT)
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

        TL failure;
        synchronized (context.faction) {
            failure = deposit(context, amount);
        }
        if (failure != null) {
            failure.send(context.player, new Refactor("<amount>", amount));
            return;
        }

        TL.COMMAND_VAULT_TNT_DEPOSIT.send(context.player,
                new Refactor("<amount>", NumberFormat.getNumberInstance(Locale.US).format(amount)));
        Records.getInstance().addRecord(context.faction, FactionAction.BANK, new FactionBankAction(context.player, amount, true, FactionBankAction.Type.TNT));
    }

    private TL deposit(CommandContext context, int amount) {
        int capacity = context.faction.getUpgrade(UpgradeType.TNT_STORAGE).getExpansion();
        if (context.faction.getTNT() > (long) capacity - amount) return TL.COMMAND_VAULT_TNT_FULL;

        PlayerInventory inventory = context.player.getInventory();
        if (countTnt(inventory) < amount) return TL.COMMAND_VAULT_TNT_INVENTORY_EMPTY;

        int remaining = amount;
        for (int slot = 0; slot < 36 && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType() != Material.TNT) continue;
            int removed = Math.min(remaining, stack.getAmount());
            remaining -= removed;
            stack.setAmount(stack.getAmount() - removed);
            inventory.setItem(slot, stack.getAmount() == 0 ? null : stack);
        }
        context.faction.depositTNT(amount);
        return null;
    }

    public static int countTnt(PlayerInventory inventory) {
        int amount = 0;
        // Main inventory and hotbar on both legacy and modern servers.
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack != null && stack.getType() == Material.TNT) amount += stack.getAmount();
        }
        return amount;
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_TNT_DESCRIPTION_DEPOSIT;
    }
}
