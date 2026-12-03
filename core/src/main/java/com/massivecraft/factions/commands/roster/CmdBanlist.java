package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.FactionBanInfo;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

import java.util.ArrayList;
import java.util.List;

public class CmdBanlist extends FCommand {

    public CmdBanlist() {
        super();
        addAlias("banlist");
        addAlias("bans");
        addAlias("banl");

        this.optionalArgs.put("faction", "faction");

        this.requirements = new CommandRequirements.Builder(Permission.BAN)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        Faction target = context.faction;
        if (!context.args.isEmpty()) {
            target = context.argAsFaction(0);
        }

        if (target == Factions.getInstance().getWilderness()) {
            TL.COMMAND_BAN_LIST_NOFACTION.send(context.player);
            return;
        }

        if (target == null) {
            TL.COMMAND_BAN_LIST_INVALID.send(context.player, new Refactor("<faction>", context.argAsString(0)));
            return;
        }

        List<String> lines = new ArrayList<>();
        lines.add(TL.COMMAND_BAN_LIST_HEADER.toString(new Refactor("<size>", target.getBannedPlayers().size()), new Refactor("<faction>", target.getTag(context.faction))));
        int i = 1;

        for (FactionBanInfo info : target.getBannedPlayers()) {
            FPlayer banned = FPlayers.getInstance().getById(info.getBanned());
            FPlayer banner = FPlayers.getInstance().getById(info.getPunisher());
            String timestamp = TL.sdf.format(info.getTime());

            lines.add(TL.COMMAND_BAN_LIST_ENTRY.toString(new Refactor("<position>", i), new Refactor("<victim>", banned.getName()), new Refactor("<player>", banner.getName()), new Refactor("<time>", timestamp)));
            i++;
        }

        for (String s : lines) {
            context.fPlayer.getPlayer().sendMessage(s);
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_BAN_LIST_DESCRIPTION;
    }
}