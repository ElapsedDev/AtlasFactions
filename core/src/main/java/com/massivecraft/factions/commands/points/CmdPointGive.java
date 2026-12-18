package com.massivecraft.factions.commands.points;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdPointGive extends FCommand {

    public CmdPointGive() {
        super();

        addAlias("give");
        addAlias("add");

        this.requiredArgs.add(0, "faction");
        this.requiredArgs.add(1, "amount");

        this.requirements = new CommandRequirements.Builder(Permission.MANAGE_POINTS)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isPointsCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.sender);
            return;
        }

        Faction target = context.argAsFaction(0);

        if (target == null || target.isSystemFaction()) {
            TL.COMMAND_CREDITS_TARGET_INVALID.send(context.sender, new Refactor("<faction>", context.argAsString(0)));
            return;
        }

        int amount = context.argAsInt(1, 0);

        int credited;
        synchronized (target) {
            int before = target.getPoints();
            target.addPoints(amount);
            credited = target.getPoints() - before;
        }

        TL.COMMAND_CREDITS_GIVE_SUCCESS.send(context.sender, new Refactor("<point>", credited),
                new Refactor("<faction>", target.getTag()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CREDITS_GIVE_DESCRIPTION;
    }

}
