package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.MissionMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdMission extends FCommand {

    public CmdMission() {
        super();

        addAlias("mission");

        this.requirements = new CommandRequirements.Builder(Permission.PERMISSIONS)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.MISSION_CONTROL)
                .build();

    }

    @Override
    public void perform(CommandContext context) {
//        new MissionRandomMenu(context.player).displayMenu();
        new MissionMenu(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_MISSION_DESCRIPTION;
    }
}
