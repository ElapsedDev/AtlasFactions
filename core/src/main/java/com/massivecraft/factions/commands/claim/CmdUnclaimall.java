package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionClaimAction;
import com.massivecraft.factions.event.LandUnclaimAllEvent;
import com.massivecraft.factions.menu.menus.ConfirmMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;

public class CmdUnclaimall extends FCommand {

    public CmdUnclaimall() {
        addAlias("unclaimall");
        addAlias("declaimall");

        this.optionalArgs.put("faction", "yours");

        this.requirements = new CommandRequirements.Builder(Permission.UNCLAIM_ALL)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.UNCLAIM)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!(context.faction.getLandRounded() > 0)) {
            TL.COMMAND_UNCLAIMALL_NOLANDCLAIMED.send(context.player);
            return;
        }

        Faction target = context.faction;

        if (context.args.size() == 1) {
            target = context.argAsFaction(0);
            if (target == null) {
                TL.GENERIC_NOFACTION_FOUND.send(context.player);
                return;
            }

            if (!context.fPlayer.isAdminBypassing()) {
                TL.ACTIONS_NOPERMISSION.send(context.player, new Refactor("<faction>", target.getTag()), new Refactor("<action>", "unclaimall land"));
                return;
            }

            Records.getInstance().addRecord(context.faction, FactionAction.CLAIM, new FactionClaimAction(context.player, false));
            Board.getInstance().unclaimAll(target.getId());
            TL.COMMAND_UNCLAIMALL_LOG.send(context.faction, new Refactor("<player>", context.fPlayer.describeTo(target, true)), new Refactor("<faction>", target.getTag()));
            return;

        }

        new ConfirmMenu(context.player, ItemLibrary.getInstance().create(ItemIcons.CONFIRM_UNCLAIM_ALL), () -> {
            LandUnclaimAllEvent unclaimAllEvent = new LandUnclaimAllEvent(context.faction, context.fPlayer);
            Bukkit.getServer().getPluginManager().callEvent(unclaimAllEvent);

            if (unclaimAllEvent.isCancelled()) return;

            Records.getInstance().addRecord(context.faction, FactionAction.CLAIM, new FactionClaimAction(context.player, false));
            Board.getInstance().unclaimAll(context.faction.getId());
            TL.COMMAND_UNCLAIMALL_UNCLAIMED.send(context.faction, new Refactor("<player>", context.fPlayer.describeTo(context.faction, true)));
            context.player.closeInventory();
        }).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_UNCLAIMALL_DESCRIPTION;
    }

}
