package com.massivecraft.factions.commands.chat;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

public class CmdChatUnignore extends FCommand {

    public CmdChatUnignore() {
        super();

        addAlias("unignore");

        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.UNIGNORE)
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

        context.fPlayer.unignore(player.getUniqueId().toString());

        TL.COMMAND_CHAT_UNIGNORE_ACTION.send(context.player, new Refactor("<player>", player.getName()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CHAT_UNIGNORE_DESCRIPTION;
    }
}
