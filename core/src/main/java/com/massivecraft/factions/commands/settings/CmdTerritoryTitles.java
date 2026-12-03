package com.massivecraft.factions.commands.settings;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.menu.menus.SettingsMenu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdTerritoryTitles extends FCommand {

    public CmdTerritoryTitles() {
        super();

        addAlias("tt");

        this.requirements = new CommandRequirements.Builder(Permission.TERRITORY_TITLES)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        boolean claimChanges = !context.fPlayer.getSetting(SettingsMenu.FactionSettings.CLAIM_CHANGES);

        TL.COMMAND_TERRITORYTITLES_TOGGLE.send(context.player, new Refactor("<status>", claimChanges ? "&aEnabled" : "&cDisabled"));

        context.fPlayer.toggleSetting(SettingsMenu.FactionSettings.CLAIM_CHANGES);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_TERRITORYTITLES_DESCRIPTION;
    }
}
