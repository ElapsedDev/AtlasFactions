package com.massivecraft.factions.commands.settings;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdMapHeight extends FCommand {

    public CmdMapHeight() {
        super();

        addAlias("mapheight");
        addAlias("mh");
        this.optionalArgs.put("height", "height");

        this.requirements = new CommandRequirements.Builder(Permission.MAPHEIGHT)
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        if (context.args.size() == 0) {
            TL.COMMAND_MAP_HEIGHT_CURRENT.send(context.player, new Refactor("<height>", context.fPlayer.getMapHeight()));
            return;
        }

        int height = context.argAsInt(0);

        context.fPlayer.setMapHeight(height);
        TL.COMMAND_MAP_HEIGHT_SET.send(context.player, new Refactor("<height>", context.fPlayer.getMapHeight()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_MAP_HEIGHT_DESCRIPTION;
    }

}
