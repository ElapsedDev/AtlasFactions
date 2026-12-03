package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionInviteAction;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.message.AtlasMessage;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;

import java.util.UUID;

public class CmdInvite extends FCommand {

    public CmdInvite() {
        super();
        addAlias("invite");
        addAlias("inv");

        this.requiredArgs.add("player name");

        this.addSubCommand(new CmdInviteList());

        this.requirements = new CommandRequirements.Builder(Permission.INVITE)
                .playerOnly()
                .withAction(PermissableAction.INVITE)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        FPlayer target = context.argAsBestFPlayerMatch(0);

        if (target == null) return;

        if (target.getFaction() == context.faction) {
            TL.COMMAND_INVITE_ALREADYMEMBER.send(context.player, new Refactor("<player>", target.getName()), new Refactor("<faction>", context.faction.getTag()));
            TL.GENERIC_YOUMAYWANT.send(context.player, new Refactor("<usage>", FCommand.getInstance().getUseageTemplate(context)));
            return;
        }

        if (AtlasConfig.getInstance().getFaction().isRosterCommand() && !AtlasConfig.getInstance().getFaction().isGrace() && !context.faction.getRoster().containsKey(target.getId())) {
            TL.COMMAND_INVITE_NOINROSTER.send(context.player);
            return;
        }

        if (context.faction.isInvited(target)) {
            TL.COMMAND_INVITE_ALREADYINVITED.send(context.player, new Refactor("<player>", target.getName()));
            return;
        }
        if (context.faction.isBanned(target)) {
            TL.COMMAND_INVITE_BANNED.send(context.player, new Refactor("<player>", target.getName()));
            return;
        }

        OfflinePlayer player = Bukkit.getOfflinePlayer(UUID.fromString(target.getId()));

        Records.getInstance().addRecord(context.faction, FactionAction.INVITE, new FactionInviteAction(context.player, player, true, false));

        context.faction.invite(target, context.fPlayer);
        // Send the invitation to the target player when online, otherwise just ignore
        if (target.isOnline()) {
            // Tooltips, colors, and commands only apply to the string immediately before it.
            AtlasMessage message = new AtlasMessage(context.fPlayer.describeTo(target, true))
                    .tooltip(TL.COMMAND_INVITE_CLICKTOJOIN.toString())
                    .command("/" + Conf.baseCommandAliases.get(0) + " join " + context.faction.getTag())
                    .then(TL.COMMAND_INVITE_INVITEDYOU.toString())
                    .color(ChatColor.YELLOW)
                    .tooltip(TL.COMMAND_INVITE_CLICKTOJOIN.toString())
                    .command("/" + Conf.baseCommandAliases.get(0) + " join " + context.faction.getTag())
                    .then(context.faction.describeTo(target)).tooltip(TL.COMMAND_INVITE_CLICKTOJOIN.toString())
                    .command("/" + Conf.baseCommandAliases.get(0) + " join " + context.faction.getTag());

            message.send(target.getPlayer());
        }

        TL.COMMAND_INVITE_INVITED.send(context.faction, new Refactor("<player>", context.fPlayer.describeTo(context.faction, true)), new Refactor("<victim>", target.describeTo(context.faction)));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_INVITE_DESCRIPTION;
    }

}
