package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;


public class CmdMap extends FCommand {

    public CmdMap() {
        super();
        addAlias("map");
        this.optionalArgs.put("on/off", "once");

        this.requirements = new CommandRequirements.Builder(Permission.MAP)
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        showMap(context);
    }

    public void showMap(CommandContext context) {

        if (context.argIsSet(0)) {

            boolean autoMap = context.argAsBool(0, !context.fPlayer.isMapAutoUpdating());

            context.fPlayer.setMapAutoUpdating(autoMap);
        }

        context.sendMessage(Board.getInstance().getMap(context.fPlayer, new FLocation(context.fPlayer), context.player.getLocation().getYaw()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_MAP_DESCRIPTION;
    }

}
