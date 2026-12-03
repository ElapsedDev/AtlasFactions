package com.massivecraft.factions.commands.power;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdLowPower extends FCommand {

    public CmdLowPower() {
        super();
        addAlias("lowpower");

        this.requirements = new CommandRequirements.Builder(Permission.POWER_ANY)
                .playerOnly()
                .memberOnly()
                .build();
    }


    @Override
    public void perform(CommandContext context) {
        double maxPower = Conf.powerPlayerMax;
        TL.COMMAND_POWER_LOW_HEADER.send(context.player, new Refactor("<maxpower>", maxPower));
        for (FPlayer fPlayer : context.faction.getFPlayers()) {
            if (fPlayer.getPower() < maxPower) {
                TL.COMMAND_POWER_LOW_FORMAT.send(context.player,
                        new Refactor("<player>", fPlayer.getName()),
                        new Refactor("<power>", fPlayer.getPower()),
                        new Refactor("<max>", maxPower));
            }
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_POWER_LOW_DESCRIPTION;
    }


}
