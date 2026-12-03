package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdAutoClaim extends FCommand {

    public CmdAutoClaim() {
        super();
        addAlias("autoclaim");

        //this.requiredArgs.add("");
        this.optionalArgs.put("faction", "your");

        this.requirements = new CommandRequirements.Builder(Permission.AUTOCLAIM)
                .playerOnly()
                .withAction(PermissableAction.CLAIM)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        Faction forFaction = context.argAsFaction(0, context.faction);

        if (forFaction == null || forFaction == context.fPlayer.getAutoClaimFor()) {
            context.fPlayer.setAutoClaimFor(null);
            TL.COMMAND_CLAIM_AUTO_DISABLED.send(context.player);
            return;
        }

        if (!context.fPlayer.canClaimForFaction(forFaction)) {

            if (context.faction == forFaction) {
                TL.ACTIONS_NOPERMISSION.send(context.player, new Refactor("<faction>", context.faction.getTag()), new Refactor("<action>", "claim"));
            } else {
                TL.COMMAND_CLAIM_AUTO_OTHERFACTION.send(context.player, new Refactor("<faction>", forFaction.describeTo(context.fPlayer)));
            }

            return;
        }

        context.fPlayer.setAutoClaimFor(forFaction);

        TL.COMMAND_CLAIM_AUTO_ENABLED.send(context.player, new Refactor("<faction>", forFaction.describeTo(context.fPlayer)));
        context.fPlayer.attemptClaim(forFaction, context.player.getLocation(), true);
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CLAIM_AUTO_DESCRIPTION;
    }

}