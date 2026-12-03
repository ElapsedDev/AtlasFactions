package com.massivecraft.factions.commands.alts;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdAltInviteList extends FCommand {

    public CmdAltInviteList() {
        super();

        addAlias("list");

        this.requirements = new CommandRequirements.Builder(Permission.ALTS)
                .withAction(PermissableAction.ALT_LIST)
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

        // Code a menu
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ALT_REVOKE_DESCRIPTION;
    }

}
