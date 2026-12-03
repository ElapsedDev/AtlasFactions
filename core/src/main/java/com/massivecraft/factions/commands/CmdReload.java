package com.massivecraft.factions.commands;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdReload extends FCommand {

    public CmdReload() {
        super();
        addAlias("reload");

        this.requirements = new CommandRequirements.Builder(Permission.RELOAD).build();
    }

    @Override
    public void perform(CommandContext context) {
        long timeInitStart = System.currentTimeMillis();
        Conf.load();
        Conf.save();
        AtlasConfig.getInstance().reload();
        FactionsPlugin.getInstance().initializeMessages();
        FactionsPlugin.getInstance().reconfigureTasks();

//        Discord.getInstance().reloadConfig();

        long timeReload = (System.currentTimeMillis() - timeInitStart);

        TL.COMMAND_RELOAD_TIME.send(context.sender, new Refactor("<time>", timeReload));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RELOAD_DESCRIPTION;
    }
}
