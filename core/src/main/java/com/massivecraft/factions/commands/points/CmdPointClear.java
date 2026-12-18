package com.massivecraft.factions.commands.points;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdPointClear extends FCommand {

    public CmdPointClear() {
        super();

        addAlias("clear");
        addAlias("cl");

        this.requiredArgs.add(0, "faction");

        this.requirements = new CommandRequirements.Builder(Permission.MANAGE_POINTS)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isPointsCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        Faction target = context.argAsFaction(0);

        if (target == null || target.isSystemFaction()) {
            TL.COMMAND_CREDITS_TARGET_INVALID.send(context.player, new Refactor("<faction>", context.argAsString(0)));
            return;
        }

        synchronized (target) {
            target.subtractPoints(target.getPoints());
        }

        TL.COMMAND_CREDITS_CLEAR.send(context.player, new Refactor("<faction>", target.getTag()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CREDITS_GIVE_DESCRIPTION;
    }


}
