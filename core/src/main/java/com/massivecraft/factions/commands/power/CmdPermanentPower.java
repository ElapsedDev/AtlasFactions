package com.massivecraft.factions.commands.power;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdPermanentPower extends FCommand {
    public CmdPermanentPower() {
        super();
        addAlias("permanentpower");
        this.requiredArgs.add("faction");
        this.requiredArgs.add("power");

        this.requirements = new CommandRequirements.Builder(Permission.SET_PERMANENTPOWER)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        Faction targetFaction = context.argAsFaction(0);
        if (targetFaction == null) {
            return;
        }

        Integer targetPower = context.argAsInt(1);

        targetFaction.setPermanentPower(targetPower);

        String change = TL.COMMAND_POWER_PERMANENT_REVOKE.toString();
        if (targetFaction.hasPermanentPower()) {
            change = TL.COMMAND_POWER_PERMANENT_GRANT.toString();
        }

        // Inform sender
        TL.COMMAND_POWER_PERMANENT_SUCCESS.send(context.player, new Refactor("<change>", change), new Refactor("<faction>", targetFaction.describeTo(context.fPlayer)));

        // Inform all other players
        for (FPlayer fplayer : targetFaction.getFPlayersWhereOnline(true)) {
            if (fplayer == context.fPlayer) {
                continue;
            }
            String blame = (context.fPlayer == null ? TL.GENERIC_SERVERADMIN.toString() : context.fPlayer.describeTo(fplayer, true));
            TL.COMMAND_POWER_PERMANENT_FACTION.send(fplayer, new Refactor("<player>", blame), new Refactor("<change>", change));
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_POWER_PERMANENT_DESCRIPTION;
    }
}
