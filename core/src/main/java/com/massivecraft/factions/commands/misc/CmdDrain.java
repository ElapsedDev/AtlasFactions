package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionDrainAction;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;


public class CmdDrain extends FCommand {


    public CmdDrain() {
        super();
        addAlias("drain");

        this.requiredArgs.add("player/all");

        this.requirements = new CommandRequirements.Builder(Permission.DRAIN)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.DRAIN)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isDrainCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        String type = context.argAsString(0);

        if (type.equalsIgnoreCase("all")) {

            double total = 0;

            for (FPlayer member : context.faction.getFPlayers()) {
                if (member.getId().equals(context.fPlayer.getId()) || PermissableAction.DRAIN.assertAccess(member)) continue;
                // The bulk operation historically targets online members.
                OfflinePlayer target = member.getPlayer();
                if (target != null) total += drain(context, member, target);
            }

            if (total == 0) {
                TL.COMMAND_DRAIN_ALL_EMPTY.send(context.player);
                return;
            }

            TL.COMMAND_DRAIN_ALL_MESSAGE.send(context.player, new Refactor("<amount>", total));
        } else {

            OfflinePlayer target = Bukkit.getOfflinePlayer(type);

            if (target == null || !target.hasPlayedBefore()) {
                TL.COMMAND_DRAIN_PLAYERMISSING.send(context.player);
                return;
            }

            if (context.player.getName().equals(target.getName())) {
                TL.COMMAND_DRAIN_CANNOTSELFDRAIN.send(context.player);
                return;
            }

            FPlayer fPlayer = FPlayers.getInstance().getByOfflinePlayer(target);

            if (!fPlayer.getFaction().equals(context.fPlayer.getFaction())) {
                TL.COMMAND_DRAIN_NOTINFACTION.send(context.player, new Refactor("<player>", target.getName()));
                return;
            }

            if (PermissableAction.DRAIN.assertAccess(fPlayer)) {
                TL.COMMAND_DRAIN_PERMISSIONBYPASS.send(context.player);
                return;
            }

            double amount = drain(context, fPlayer, target);
            if (amount == 0) {
                TL.COMMAND_VAULT_MONEY_FAILED.send(context.player);
                return;
            }
            TL.COMMAND_DRAIN_USE.send(
                    context.player,
                    new Refactor("<amount>", amount),
                    new Refactor("<player>", target.getName())
            );
        }
    }

    private double drain(CommandContext context, FPlayer member, OfflinePlayer target) {
        double amount = EconomyHook.getInstance().getBalance(target);
        if (!Double.isFinite(amount) || amount <= 0) return 0;
        // Faction and target eligibility are checked above. The adapter refunds a rejected transfer.
        if (!EconomyHook.getInstance().transferMoney(member, member, context.fPlayer, amount, false)) return 0;
        Records.getInstance().addRecord(context.faction, FactionAction.DRAIN,
                new FactionDrainAction(context.player, target, amount));
        return amount;
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_DRAIN_DESCRIPTION;
    }

}
