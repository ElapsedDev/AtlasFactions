package com.massivecraft.factions.commands.chat;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

public class CmdChatIgnore extends FCommand {

    public CmdChatIgnore() {
        super();

        addAlias("ignore");

        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.IGNORE)
                .memberOnly()
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        OfflinePlayer player = Bukkit.getOfflinePlayer(context.argAsString(0));

        if (player == null || !player.hasPlayedBefore()) {
            TL.COMMAND_CHAT_INVALID_PLAYER.send(context.player);
            return;
        }

        context.fPlayer.ignore(player.getUniqueId().toString());

        TL.COMMAND_CHAT_IGNORE_ACTION.send(context.player, new Refactor("<player>", player.getName()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CHAT_IGNORE_DESCRIPTION;
    }
}
