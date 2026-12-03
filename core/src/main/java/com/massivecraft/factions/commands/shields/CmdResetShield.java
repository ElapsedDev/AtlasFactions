package com.massivecraft.factions.commands.shields;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

/**
 * Created by Peyton on 3/1/2021 9:47 PM.
 */
public class CmdResetShield extends FCommand {


    public CmdResetShield() {
        addAlias("resetshield");
        addAlias("shieldreset");

        this.requiredArgs.add("faction");

        this.requirements = new CommandRequirements.Builder(Permission.SHIELDS_ADMIN)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        Faction faction = context.argAsFaction(0);

        faction.setShieldStart(0);
        faction.setShieldEnd(0);
        faction.setPendingShieldEnd(0);
        faction.setPendingShieldStart(0);

        TL.COMMAND_SHIELD_RESET_SELF_SUCCESS.send(context.player, new Refactor("<faction>", faction.getTag()));

    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_SHIELD_RESET_DESCRIPTION;
    }
}
