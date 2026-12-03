package com.massivecraft.factions.commands.alts;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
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

public class CmdAltInvite extends FCommand {

    public CmdAltInvite() {
        super();
        addAlias("invite");
        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.INVITE)
                .withAction(PermissableAction.ALT_INVITE)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isAltCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        FPlayer target = context.argAsBestFPlayerMatch(0);
        if (target == null) {
            return;
        }

        if (target.getFaction() == context.faction) {
            TL.COMMAND_INVITE_ALREADYMEMBER.send(context.player, new Refactor("<player>", target.getName()), new Refactor("<faction>", context.faction.getTag()));
            return;
        }

        if (context.faction.isBanned(target)) {
            TL.COMMAND_INVITE_BANNED.send(context.player, new Refactor("<player>", target.getName()));
            return;
        }

        OfflinePlayer player = Bukkit.getOfflinePlayer(UUID.fromString(target.getId()));

        context.faction.deinvite(target);
        Records.getInstance().addRecord(context.faction, FactionAction.INVITE, new FactionInviteAction(context.player, player, true, true));
        context.faction.altInvite(target);

        if (target.isOnline()) {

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
            return;
        }


        TL.COMMAND_ALT_INVITE_INVITED_ALT.send(context.faction, new Refactor("<player>", context.fPlayer.describeTo(context.faction, true)), new Refactor("<victim>", target.describeTo(context.faction)));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ALT_INVITE_DESCRIPTION;
    }
}
