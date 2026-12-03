package com.massivecraft.factions.commands.media;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdDiscordSet extends FCommand {

    public CmdDiscordSet() {
        super();

        addAlias("setdiscord");
        this.requiredArgs.add("link");

        this.requirements = new CommandRequirements.Builder(Permission.DISCORD)
                .withAction(PermissableAction.DISCORD_SET)
                .playerOnly()
                .memberOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isDiscordCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        String link = context.argAsString(0);

        if (link == null) return;

        context.faction.setDiscord(link);
        TL.COMMAND_MEDIA_DISCORD_SET_SUCCESSFUL.send(context.player, new Refactor("<link>", link));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_MEDIA_DISCORD_SET_DESCRIPTION;
    }
}
