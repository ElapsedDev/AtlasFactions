package com.massivecraft.factions.commands.alts;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdAltRevoke extends FCommand {

    public CmdAltRevoke() {
        super();

        addAlias("revoke");

        this.requirements = new CommandRequirements.Builder(Permission.ALTS)
                .withAction(PermissableAction.ALT_INVITE)
                .memberOnly()
                .playerOnly()
                .build();

        this.requiredArgs.add("player");

    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isAltCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        Faction faction = context.faction;
        FPlayer fPlayer = context.argAsFPlayer(0);

        faction.deinvite(fPlayer);

        TL.COMMAND_ALT_REVOKE_NOTIFICATION.send(context.player, new Refactor("<player>", fPlayer.getName()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_ALT_REVOKE_DESCRIPTION;
    }

}
