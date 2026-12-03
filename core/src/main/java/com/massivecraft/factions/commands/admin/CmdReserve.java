package com.massivecraft.factions.commands.admin;

import com.massivecraft.factions.FactionData;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.FactionTagReserve;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdReserve extends FCommand {

    public CmdReserve() {
        super();
        addAlias("reserve");
        this.requiredArgs.add("tag");
        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.RESERVE)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        FactionTagReserve reservedFaction = null;


        for (FactionTagReserve data : FactionData.getInstance().getReversedTags()) {
            if (data.getFaction().equalsIgnoreCase(context.argAsString(0))) {
                reservedFaction = data;
            }
        }

        if (reservedFaction != null) {
            TL.COMMAND_RESERVE_ALREADYRESERVED.send(context.player, new Refactor("<faction>", context.argAsString(0)));
            return;
        }

        TL.COMMAND_RESERVE_ADD.send(context.player, new Refactor("<faction>", context.argAsString(0)), new Refactor("<player>", context.argAsString(1)));
        FactionData.getInstance().addReversedTag(new FactionTagReserve(context.argAsString(1), context.argAsString(0)));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_RESERVE_DESCRIPTION;
    }
}
