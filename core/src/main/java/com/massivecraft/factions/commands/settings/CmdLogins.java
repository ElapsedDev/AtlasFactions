package com.massivecraft.factions.commands.settings;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdLogins extends FCommand {

    public CmdLogins() {
        super();
        addAlias("login");
        addAlias("logins");
        addAlias("logout");
        addAlias("logouts");

        this.requirements = new CommandRequirements.Builder(Permission.MONITOR_LOGINS)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isLoginMonitorCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        boolean monitor = context.fPlayer.getSetting(SettingsMenu.FactionSettings.LOGIN_MONITOR);

        TL.COMMAND_LOGINS_TOGGLE.send(context.player, new Refactor("<status>", monitor ? "&aEnabled" : "&cDisabled"));

        context.fPlayer.toggleSetting(SettingsMenu.FactionSettings.LOGIN_MONITOR);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_LOGINS_DESCRIPTION;
    }
}
