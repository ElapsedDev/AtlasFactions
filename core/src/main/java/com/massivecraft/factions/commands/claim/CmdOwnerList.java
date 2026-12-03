package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;


public class CmdOwnerList extends FCommand {

    public CmdOwnerList() {
        super();
        addAlias("ownerlist");

        this.requirements = new CommandRequirements.Builder(Permission.OWNERLIST)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        boolean hasBypass = context.fPlayer.isAdminBypassing();

        if (!hasBypass && !context.assertHasFaction()) {
            return;
        }

        if (!Conf.ownedAreasEnabled) {
            TL.COMMAND_OWNER_LIST_DISABLED.send(context.player);
            return;
        }

        FLocation flocation = new FLocation(context.fPlayer);

        if (Board.getInstance().getFactionAt(flocation) != context.faction) {
            if (!hasBypass) {
                TL.COMMAND_OWNER_LIST_WRONGFACTION.send(context.player);
                return;
            }
            //TODO: This code won't ever be called.
            context.faction = Board.getInstance().getFactionAt(flocation);
            if (!context.faction.isNormal()) {
                TL.COMMAND_OWNER_LIST_NOTCLAIMED.send(context.player);
                return;
            }
        }

        String owners = context.faction.getOwnerListString(flocation);

        if (owners == null || owners.isEmpty()) {
            TL.COMMAND_OWNER_LIST_NONE.send(context.player);
            return;
        }

        TL.COMMAND_OWNER_LIST_OWNERS.send(context.player, new Refactor("<owners>", owners));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_OWNER_LIST_DESCRIPTION;
    }
}
