package com.massivecraft.factions.commands.points;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdPointTake extends FCommand {


    public CmdPointTake() {
        super();

        addAlias("remove");
        addAlias("take");
        this.requiredArgs.add(0, "faction");
        this.requiredArgs.add(1, "amount");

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

        int amount = context.argAsInt(1, 0);
        int deducted;
        synchronized (target) {
            int before = target.getPoints();
            target.subtractPoints(amount);
            deducted = before - target.getPoints();
        }

        TL.COMMAND_CREDITS_TAKE.send(context.player, new Refactor("<faction>", target.getTag()),
                new Refactor("<point>", deducted));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CREDITS_TAKE_DESCRIPTION;
    }

}
