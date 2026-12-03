package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.*;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRotationAction;
import com.massivecraft.factions.event.FPlayerLeaveEvent;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.message.AtlasMessage;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.ConsoleCommandSender;

import java.util.UUID;
import java.util.logging.Level;

public class CmdKick extends FCommand {

    public CmdKick() {
        super();
        addAlias("kick");
        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.KICK)
                .playerOnly()
                .withAction(PermissableAction.KICK)
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        FPlayer toKick = context.argAsBestFPlayerMatch(0);

        if (toKick == null) {
            AtlasMessage msg = new AtlasMessage(TL.COMMAND_KICK_CANDIDATES.toString()).color(ChatColor.GOLD);
            for (FPlayer player : context.faction.getFPlayersWhereRole(Role.NORMAL)) {
                String s = player.getName();
                msg.then(s + " ").color(ChatColor.WHITE).tooltip(TL.COMMAND_KICK_CLICKTOKICK.toString() + s).command("/" + Conf.baseCommandAliases.get(0) + " kick " + s);
            }
            if (context.fPlayer.getRole().isAtLeast(Role.COLEADER)) {
                // For both coleader and admin, add mods.
                for (FPlayer player : context.faction.getFPlayersWhereRole(Role.MODERATOR)) {
                    String s = player.getName();
                    msg.then(s + " ").color(ChatColor.GRAY).tooltip(TL.COMMAND_KICK_CLICKTOKICK.toString() + s).command("/" + Conf.baseCommandAliases.get(0) + " kick " + s);
                }
                if (context.fPlayer.getRole() == Role.LEADER) {
                    // Only add coleader to this for the leader.
                    for (FPlayer player : context.faction.getFPlayersWhereRole(Role.COLEADER)) {
                        String s = player.getName();
                        msg.then(s + " ").color(ChatColor.RED).tooltip(TL.COMMAND_KICK_CLICKTOKICK.toString() + s).command("/" + Conf.baseCommandAliases.get(0) + " kick " + s);
                    }
                }
            }

            context.sendMessage(msg);
            return;
        }

        if (context.fPlayer == toKick) {
            TL.COMMAND_KICK_SELF.send(context.player);
            TL.GENERIC_YOUMAYWANT.send(context.player, new Refactor("<usage>", FCommand.getInstance().getUseageTemplate(context)));
            return;
        }

        Faction toKickFaction = toKick.getFaction();

        if (toKickFaction.isWilderness()) {
            context.sender.sendMessage(TL.COMMAND_KICK_NONE.toString());
            return;
        }

        // This permission check has been cleaned to be more understandable and logical
        // Unless is admin,
        // - Check for the kick permission.
        // - Make sure the player is in the faction.
        // - Make sure the kicked player has lower rank than the kicker.
        if (!context.fPlayer.isAdminBypassing()) {
            if (toKickFaction != context.faction) {
                TL.COMMAND_KICK_NOTMEMBER.send(context.player, new Refactor("<player>", toKick.describeTo(context.fPlayer, true)), new Refactor("<faction>", context.faction.describeTo(context.fPlayer)));
                return;
            }
            if (toKick.getRole().value >= context.fPlayer.getRole().value) {
                TL.COMMAND_KICK_INSUFFICIENTRANK.send(context.player);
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

        try {
            TL.COMMAND_KICK_FACTION.send(toKickFaction, new Refactor("<player>", context.fPlayer.describeTo(toKick, true)), new Refactor("<victim>", toKick.describeTo(toKickFaction, true)));
        } catch (RuntimeException failure) {
            reportMessageFailure("faction", context, toKick, toKickFaction, failure);
        }

        try {
            TL.COMMAND_KICK_KICKED.send(toKick, new Refactor("<player>", context.fPlayer.describeTo(toKick, true)), new Refactor("<victim>", toKick.describeTo(toKickFaction)));
        } catch (RuntimeException failure) {
            reportMessageFailure("player", context, toKick, toKickFaction, failure);
        }

        if (toKickFaction != context.faction) {
            TL.COMMAND_KICK_KICKS.send(context.player, new Refactor("<player>", toKick.describeTo(context.fPlayer)), new Refactor("<faction>", toKickFaction.describeTo(context.fPlayer)));
        }
        if (Conf.logFactionKick) {
            TL.print(Level.INFO, (context.sender instanceof ConsoleCommandSender ? "A console command" : context.fPlayer.getName()) + " kicked " + toKick.getName() + " from the faction: " + toKickFaction.getTag());
        }
        if (toKick.getRole() == Role.LEADER) {
            toKickFaction.promoteNewLeader();
        }

        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(UUID.fromString(toKick.getId()));

        Records.getInstance().addRecord(toKickFaction, FactionAction.ROTATION, new FactionRotationAction(context.player, offlinePlayer, FactionRotationAction.RotationReason.KICK, FactionRotationAction.RotationGroup.FACTION));

        toKickFaction.deinvite(toKick);
        toKick.resetFactionData();
    }

    private void reportMessageFailure(String audience, CommandContext context, FPlayer target,
                                      Faction faction, RuntimeException failure) {
        FactionsPlugin.getInstance().getLogger().log(
                Level.WARNING,
                "Failed to send the " + audience + " kick message"
                        + " [actorId=" + context.fPlayer.getId()
                        + ", targetId=" + target.getId()
                        + ", factionId=" + faction.getId()
                        + "]. The kick will continue.",
                failure
        );
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_KICK_DESCRIPTION;
    }

}
