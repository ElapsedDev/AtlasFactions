package com.massivecraft.factions.commands.power;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdPower extends FCommand {

    public CmdPower() {
        super();
        addAlias("power");
        addAlias("pow");
        this.optionalArgs.put("player name", "you");

        this.requirements = new CommandRequirements.Builder(Permission.POWER)
                .build();

    }

    @Override
    public void perform(CommandContext context) {
        FPlayer target = context.argAsBestFPlayerMatch(0, context.fPlayer);
        if (target == null) {
            return;
        }

        if (target != context.fPlayer && !Permission.POWER_ANY.has(context.sender, true)) {
            return;
        }

        double powerBoost = target.getPowerBoost();
        String boost = (powerBoost == 0.0) ? "" : (powerBoost > 0.0 ? TL.COMMAND_POWER_BONUS.toString() : TL.COMMAND_POWER_PENALTY.toString()) + powerBoost + ")";
        TL.COMMAND_POWER_POWER.send(context.player,
                new Refactor("<player>", target.describeTo(context.fPlayer, true)),
                new Refactor("<power>", target.getPowerRounded()),
                new Refactor("<max>", target.getPowerMaxRounded()),
                new Refactor("<boost>", boost));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_POWER_DESCRIPTION;
    }

}
