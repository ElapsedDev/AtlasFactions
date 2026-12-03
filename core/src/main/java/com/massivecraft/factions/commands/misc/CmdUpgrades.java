package com.massivecraft.factions.commands.misc;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.FactionUpgradeMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdUpgrades extends FCommand {

    public CmdUpgrades() {
        super();
        addAlias("upgrades");
        addAlias("upgrade");

        this.requirements = new CommandRequirements.Builder(Permission.UPGRADES)
                .withAction(PermissableAction.UPGRADES)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isUpgradesCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        new FactionUpgradeMenu(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_UPGRADES_DESCRIPTION;
    }

}
