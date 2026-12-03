package com.massivecraft.factions.commands.defaults;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.event.FactionDisbandEvent.PlayerDisbandReason;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.menus.ConfirmMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.tasks.FlyControl;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.command.ConsoleCommandSender;


public class CmdDisband extends FCommand {

    public CmdDisband() {
        super();
        addAlias("disband");

        this.optionalArgs.put("faction tag", "yours");

        this.requirements = new CommandRequirements.Builder(Permission.DISBAND)
                .withAction(PermissableAction.DISBAND)
                .build();

    }

    @Override
    public void perform(CommandContext context) {
        // The faction, default to your own.. but null if console sender.
        Faction faction = context.argAsFaction(0, context.fPlayer == null ? null : context.faction);
        if (faction == null) return;

        boolean isMyFaction = context.fPlayer != null && faction == context.faction;

        if (!isMyFaction) {
            if (!Permission.DISBAND_ANY.has(context.sender, true)) {
                return;
            }
        }

        if (!faction.isNormal()) {
            TL.COMMAND_DISBAND_IMMUTABLE.send(context.player);
            return;
        }
        if (faction.isPermanent()) {
            TL.COMMAND_DISBAND_MARKEDPERMANENT.send(context.player);
            return;
        }

        // THis means they are a console command sender.
        if (context.player == null) {
            faction.disband(null, PlayerDisbandReason.PLUGIN);
            return;
        }

        if (context.fPlayer.getRole() != Role.LEADER) {
            TL.COMMAND_DISBAND_NOT_LEADER.send(context.player);
            return;
        }

        new ConfirmMenu(context.player, ItemLibrary.getInstance().create(ItemIcons.CONFIRM_DISBAND), () -> {
            for (FPlayer follower : FPlayers.getInstance().getOnlinePlayers()) {
                String amountString = context.sender instanceof ConsoleCommandSender ? TL.GENERIC_SERVERADMIN.toString() : context.fPlayer.describeTo(follower);
                FlyControl.canFly(context.fPlayer, false);
                if (follower.getFaction() == faction) {
                    if (!follower.getRole().equals(Role.LEADER)) {
                        TL.COMMAND_DISBAND_BROADCAST_YOURS.send(follower, new Refactor("<player>", amountString));
                    }
                } else {
                    if (AtlasConfig.getInstance().getFaction().isBroadcastDisband()) {
                        TL.COMMAND_DISBAND_BROADCAST_NOTYOURS.send(follower, new Refactor("<player>", amountString), new Refactor("<faction>", faction.getTag(follower)));
                    }
                }
            }
            faction.disband(context.player, PlayerDisbandReason.COMMAND);
            TL.COMMAND_DISBAND_PLAYER.send(context.player);
            context.player.closeInventory();
        }).displayMenu();
    }


    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_DISBAND_DESCRIPTION;
    }
}
