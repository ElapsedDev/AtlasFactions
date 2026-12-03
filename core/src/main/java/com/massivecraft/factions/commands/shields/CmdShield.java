package com.massivecraft.factions.commands.shields;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.ShieldMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.commands.CommandVisibility;
import com.massivecraft.factions.message.TL;

public class CmdShield extends FCommand {

    public CmdShield() {
        super();

        addAlias("shield");

        this.requirements = new CommandRequirements.Builder(Permission.SHIELDS)
                .withAction(PermissableAction.SHIELDS)
                .memberOnly()
                .build();

        this.visibility = CommandVisibility.SECRET;
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isFactionShieldsCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        new ShieldMenu(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SHIELD_DESCRIPTION;
    }

}
