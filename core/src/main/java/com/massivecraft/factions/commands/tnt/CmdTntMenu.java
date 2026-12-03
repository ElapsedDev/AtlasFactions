package com.massivecraft.factions.commands.tnt;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.TNTFillMenu;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdTntMenu extends FCommand {

    public CmdTntMenu() {
        super();

        addAlias("menu");

        this.requirements = new CommandRequirements.Builder(Permission.TNTFILL)
                .playerOnly()
                .withAction(PermissableAction.TNT_FILL)
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isTntFillCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        new TNTFillMenu(context.player).displayMenu();
    }


    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VAULT_TNT_FILL_DESCRIPTION;
    }
}
