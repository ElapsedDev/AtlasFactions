package com.massivecraft.factions.commands.chat;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdToggleAllianceChat extends FCommand {

    public CmdToggleAllianceChat() {
        super();
        addAlias("tac");
        addAlias("togglealliancechat");
        addAlias("ac");

        this.requirements = new CommandRequirements.Builder(Permission.TOGGLE_ALLIANCE_CHAT)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!Conf.factionOnlyChat) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        boolean ignoring = context.fPlayer.isIgnoreAllianceChat();

        if (ignoring) {
            TL.COMMAND_TOGGLEALLIANCECHAT_UNIGNORE.send(context.player);
        } else {
            TL.COMMAND_TOGGLEALLIANCECHAT_IGNORE.send(context.player);
        }

        context.fPlayer.setIgnoreAllianceChat(!ignoring);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_TOGGLEALLIANCECHAT_DESCRIPTION;
    }

}
