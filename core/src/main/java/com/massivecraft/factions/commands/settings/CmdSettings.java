package com.massivecraft.factions.commands.settings;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.FactionSettingsMenu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdSettings extends FCommand {

    public CmdSettings() {
        super();
        addAlias("settings");

        this.requirements = new CommandRequirements.Builder(Permission.SETTINGS)
                .playerOnly()
                .build();
    }


    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isPlayerSettingsCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        new FactionSettingsMenu(context.player).displayMenu();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SETTINGS_DESCRIPTION;
    }
}
