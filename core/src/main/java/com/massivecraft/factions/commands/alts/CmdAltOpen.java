package com.massivecraft.factions.commands.alts;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdAltOpen extends FCommand {

    public CmdAltOpen() {
        super();

        addAlias("open");

        this.requirements = new CommandRequirements.Builder(Permission.ALTS)
                .withAction(PermissableAction.ALT_OPEN_CLOSE)
                .memberOnly()
                .playerOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isAltCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        Faction faction = context.faction;

        faction.setAltOpen(true);

        TL.COMMAND_ALT_OPEN_SELFNOTIFCATION.send(context.player);

        TL.COMMAND_ALT_OPEN_NOTIFICATION.send(faction, new Refactor("<player>", context.player.getName()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ALT_OPEN_DESCRIPTION;
    }
}
