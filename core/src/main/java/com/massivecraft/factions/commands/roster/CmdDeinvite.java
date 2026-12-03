package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.*;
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
import org.bukkit.ChatColor;

public class CmdDeinvite extends FCommand {

    public CmdDeinvite() {
        super();
        addAlias("deinvite");
        addAlias("deinv");

        this.optionalArgs.put("player name", "name");

        this.requirements = new CommandRequirements.Builder(Permission.DEINVITE)
                .withAction(PermissableAction.INVITE)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        // Check if arg 0 == null do you don't have
        // `No player "null" could be found.` message.
        if (context.args.size() == 0 || context.args.get(0) == null) {
            AtlasMessage msg = new AtlasMessage(TL.COMMAND_DEINVITE_CANDEINVITE.toString()).color(ChatColor.GOLD);
            for (String id : context.faction.getInvites()) {
                FPlayer fp = FPlayers.getInstance().getById(id);
                String name = fp != null ? fp.getName() : id;
                msg.then(name + " ").color(ChatColor.WHITE).tooltip(TL.COMMAND_DEINVITE_CLICKTODEINVITE.toString(new Refactor("<player>", name))).command("/" + Conf.baseCommandAliases.get(0) + " deinvite " + name);
            }
            context.sendMessage(msg);
            return;
        }

        FPlayer you = context.argAsBestFPlayerMatch(0);

        if (you == null) {
            AtlasMessage msg = new AtlasMessage(TL.COMMAND_DEINVITE_CANDEINVITE.toString()).color(ChatColor.GOLD);
            for (String id : context.faction.getInvites()) {
                FPlayer fp = FPlayers.getInstance().getById(id);
                String name = fp != null ? fp.getName() : id;
                msg.then(name + " ").color(ChatColor.WHITE).tooltip(TL.COMMAND_DEINVITE_CLICKTODEINVITE.toString(new Refactor("<player>", name))).command("/" + Conf.baseCommandAliases.get(0) + " deinvite " + name);
            }
            context.sendMessage(msg);
            return;
        }

        if (you.getFaction() == context.faction) {
            TL.COMMAND_DEINVITE_ALREADYMEMBER.send(context.player, new Refactor("<player>", you.getName()), new Refactor("<faction>", context.faction.getTag()));
            TL.COMMAND_DEINVITE_MIGHTWANT.send(context.player, new Refactor("<usage>", FCommand.getInstance().getUseageTemplate(context)));
            return;
        }

        Records.getInstance().addRecord(context.faction, FactionAction.INVITE, new FactionInviteAction(context.player, you.getPlayer(), false, false));

        context.faction.deinvite(you);

        TL.COMMAND_DEINVITE_REVOKED.send(you, new Refactor("<player>", context.fPlayer.describeTo(you)), new Refactor("<faction>", context.faction.describeTo(you)));
        TL.COMMAND_DEINVITE_REVOKES.send(context.faction, new Refactor("<player>", context.fPlayer.describeTo(context.faction)), new Refactor("<victim>", you.describeTo(context.faction)));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_DEINVITE_DESCRIPTION;
    }

}
