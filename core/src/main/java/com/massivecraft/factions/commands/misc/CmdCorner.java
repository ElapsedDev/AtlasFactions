package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.CornerPanelMenu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdCorner extends FCommand {

    public CmdCorner() {
        super();

        addAlias("corners");
        addAlias("corner");

        this.requirements = new CommandRequirements.Builder(Permission.CORNER)
                .playerOnly()
                .build();
    }


    @Override
    public void perform(CommandContext context) {
        new CornerPanelMenu(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CORNER_DESCRIPTION;
    }
}
