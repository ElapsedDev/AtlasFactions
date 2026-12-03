package com.massivecraft.factions.commands.alts;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCmdRoot;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.event.FPlayerLeaveEvent;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.command.ConsoleCommandSender;

import java.util.logging.Level;

public class CmdAltKick extends FCommand {

    public CmdAltKick(){
        super();
        addAlias("kick");
        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.ALTS)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.ALT_KICK)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isAltCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        FPlayer toKick = context.argIsSet(0) ? context.argAsBestFPlayerMatch(0) : null;

        if (toKick == null) {
            TL.COMMAND_ALT_KICK_NOTMEMBER.send(context.player);
            return;
        }

        if (context.fPlayer == toKick) {
            TL.COMMAND_KICK_SELF.send(context.player);
            TL.GENERIC_YOUMAYWANT.send(context.player, new Refactor("<usage>", FCmdRoot.getInstance().getUseageTemplate(context)));
            return;
        }

        Faction toKickFaction = toKick.getFaction();

        if (toKickFaction.isWilderness()) {
            TL.COMMAND_KICK_NONE.send(context.player);
            return;
        }

        // players with admin-level "disband" permission can bypass these
        // requirements
        if (!Permission.KICK_ANY.has(context.sender)) {
            if (toKickFaction != context.faction) {
                TL.COMMAND_KICK_NOTMEMBER.send(context.player, new Refactor("<player>", toKick.describeTo(context.fPlayer, true)), new Refactor("<faction>", context.faction.describeTo(context.fPlayer)));
                return;
            }

            if (!toKick.isAlt()) {
                TL.COMMAND_ALT_KICK_NOTALT.send(context.player);
                return;
            }

            if (!Conf.canLeaveWithNegativePower && toKick.getPower() < 0) {
                TL.COMMAND_KICK_NEGATIVEPOWER.send(context.player);
                return;
            }
        }

        // trigger the leave event (cancellable) [reason:kicked]
        FPlayerLeaveEvent event = new FPlayerLeaveEvent(toKick, toKick.getFaction(), FPlayerLeaveEvent.PlayerLeaveReason.KICKED);
        Bukkit.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        TL.COMMAND_KICK_FACTION.send(toKickFaction, new Refactor("<player>", context.fPlayer.describeTo(toKickFaction, true)), new Refactor("<victim>", toKick.describeTo(toKickFaction, true)));

        TL.COMMAND_KICK_KICKED.send(toKick, new Refactor("<player>", context.fPlayer.describeTo(toKick, true)), new Refactor("<faction>", toKickFaction.describeTo(toKick)));

        if (toKickFaction != context.faction) {
            TL.COMMAND_KICK_KICKS.send(context.player, new Refactor("<player>", toKick.describeTo(context.fPlayer)), new Refactor("<faction>", toKickFaction.describeTo(context.fPlayer)));
        }

        if (Conf.logFactionKick) {
            TL.print(Level.INFO, (context.sender instanceof ConsoleCommandSender ? "A console command" : context.fPlayer.getName()) + " kicked " + toKick.getName() + " from the faction: "
                    + toKickFaction.getTag());
        }
        // SHOULD NOT BE POSSIBLE BUT KEPT INCASE
        if (toKick.getRole() == Role.LEADER) {
            toKickFaction.promoteNewLeader();
        }


        toKickFaction.removeAltPlayer(toKick);
        toKickFaction.deinvite(toKick);
        toKick.resetFactionData();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ALT_KICK_DESCRIPTION;
    }

}
