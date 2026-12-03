package com.massivecraft.factions.commands;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.Permission;

public class CmdVersion extends FCommand {

    public CmdVersion() {
        addAlias("version");
        addAlias("ver");

        this.requirements = new CommandRequirements.Builder(Permission.VERSION).build();
    }

    @Override
    public void perform(CommandContext context) {
        String pluginName = AtlasConfig.getInstance().getPlugin().getPluginName();

        TL.COMMAND_VERSION_NAME.send(
                context.sender,
                new Refactor("<plugin-name>", pluginName),
                new Refactor("FactionsUUID", pluginName)
        );
        TL.COMMAND_VERSION_VERSION.send(
                context.sender,
                new Refactor("<name>", FactionsPlugin.getInstance().getDescription().getFullName())
        );
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_VERSION_DESCRIPTION;
    }
}
