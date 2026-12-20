package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class CmdShowInvites extends FCommand {

    private static final Pattern PLAYER_ID = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    public CmdShowInvites() {
        this("showinvites");
    }

    CmdShowInvites(String alias) {
        addAlias(alias);
        this.requirements = new CommandRequirements.Builder(Permission.SHOW_INVITES)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        sendInvites(context, TL.COMMAND_SHOWINVITES_PENDING, TL.COMMAND_SHOWINVITES_CLICKTOREVOKE);
    }

    static void sendInvites(CommandContext context, TL heading, TL tooltip) {
        AtlasMessage msg = new AtlasMessage(heading.toString()).color(ChatColor.GOLD);
        List<String> invites;
        synchronized (context.faction) {
            invites = new ArrayList<>(context.faction.getInvites());
        }
        for (String id : invites) {
            // getById creates a player. Only canonical UUIDs can be saved as player keys.
            if (id == null || !PLAYER_ID.matcher(id).matches()) continue;
            FPlayer fp = FPlayers.getInstance().getById(id);
            String name = fp != null ? fp.getName() : id;
            msg.then(name + " ").color(ChatColor.WHITE)
                    .tooltip(tooltip.toString(new Refactor("<player>", name)))
                    .command("/" + Conf.baseCommandAliases.get(0) + " deinvite " + name);
        }

        context.sendMessage(msg);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SHOWINVITES_DESCRIPTION;
    }
}
