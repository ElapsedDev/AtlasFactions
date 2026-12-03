package com.massivecraft.factions.commands.settings;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdSpawner extends FCommand {

    public CmdSpawner() {
        super();
        addAlias("spawner");
        addAlias("spawners");

        this.requirements = new CommandRequirements.Builder(Permission.MONITOR_SPAWNERS)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        boolean spawnerMonitor = context.fPlayer.getSetting(SettingsMenu.FactionSettings.SPAWNER_MONITOR);

        TL.COMMAND_SPAWNERS_TOGGLE.send(context.player, new Refactor("<status>", spawnerMonitor ? "&aEnabled" : "&cDisabled"));

        context.fPlayer.toggleSetting(SettingsMenu.FactionSettings.SPAWNER_MONITOR);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SPAWNERS_DESCRIPTION;
    }
}