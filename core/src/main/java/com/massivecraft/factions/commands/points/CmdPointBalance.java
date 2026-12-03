package com.massivecraft.factions.commands.points;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdPointBalance extends FCommand {

    public CmdPointBalance() {
        super();

        addAlias("balance");
        addAlias("bal");
        addAlias("b");

        this.optionalArgs.put("faction", "you");

        this.requirements = new CommandRequirements.Builder(Permission.VAULT)
                .memberOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        if (!AtlasConfig.getInstance().getFaction().isPointsCommand()) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }

        Faction faction = context.argAsFaction(0, context.faction);

        if (faction.getId().equals(context.faction.getId())) {
            TL.COMMAND_CREDITS_CURRENT.send(context.player, new Refactor("<point>", faction.getPoints()), new Refactor("<faction>", faction.getTag()));
        } else {
            TL.COMMAND_CREDITS_TARGET.send(context.player, new Refactor("<point>", faction.getPoints()), new Refactor("<faction>", faction.getTag()));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CREDITS_BALANCE_DESCRIPTION;
    }
}
