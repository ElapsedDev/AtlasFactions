package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRotationAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.TL;

public class CmdLeave extends FCommand {

    public CmdLeave() {
        super();
        addAlias("leave");

        this.requirements = new CommandRequirements.Builder(Permission.LEAVE)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!context.faction.isSystemFaction()) {

            if (context.fPlayer != null && context.faction != null && context.faction.getFPlayerLeader() != null && context.fPlayer.getId().equals(context.faction.getFPlayerLeader().getId())) {
                context.player.performCommand("f disband");
                return;
            }

            Records.getInstance().addRecord(context.faction, FactionAction.ROTATION, new FactionRotationAction(null, context.player, FactionRotationAction.RotationReason.SELF_LEAVE, FactionRotationAction.RotationGroup.FACTION));
        }

        context.fPlayer.leave();
    }

    @Override
    public TL getUsageTranslation() {
        return TL.LEAVE_DESCRIPTION;
    }

}
