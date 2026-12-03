package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionClaimAction;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.SpiralTask;
import com.massivecraft.factions.message.TL;

import java.util.HashSet;
import java.util.Set;


public class CmdClaim extends FCommand {

    public CmdClaim() {
        super();
        addAlias("claim");

        //this.requiredArgs.add("");
        this.optionalArgs.put("radius", "1");
        this.optionalArgs.put("faction", "your");

        this.requirements = new CommandRequirements.Builder(Permission.CLAIM)
                .withAction(PermissableAction.CLAIM)
                .playerOnly()
                .build();

    }

    @Override
    public void perform(CommandContext context) {

        // Read and validate input
        final Faction forFaction = (context.fPlayer.isAdminBypassing() || context.player.isOp()) ? context.argAsFaction(1, context.faction) : context.fPlayer.getFaction();
        int radius = context.argAsInt(0, 1);

        if (radius < 1) {
            TL.COMMAND_CLAIM_INVALIDRADIUS.send(context.player);
            return;
        }

        if (radius < 2) {
            // single chunk
            boolean success = context.fPlayer.attemptClaim(forFaction, context.player.getLocation(), true);

            if (success && !forFaction.isSystemFaction()) {
                Records.getInstance().addRecord(forFaction, FactionAction.CLAIM, new FactionClaimAction(context.player, true, new FLocation(context.player.getLocation())));
            }
        } else {
            // radius claim
            if (!Permission.CLAIM_RADIUS.has(context.sender, true)) return;

            new SpiralTask(new FLocation(context.player), radius) {
                private final int limit = Conf.radiusClaimFailureLimit - 1;
                private int failCount = 0;
                private int amountOfClaimed = 0;
                private final Set<FLocation> fLocations = new HashSet<>();

                @Override
                public boolean work() {

                    boolean success = context.fPlayer.attemptClaim(forFaction, new FLocation(this.currentLocation()), true, false);

                    if (success) {
                        this.fLocations.add(new FLocation(this.currentLocation()));
                        failCount = 0;
                        amountOfClaimed++;
                    } else if (failCount++ >= limit) {
                        this.stop();
                        return false;
                    }

                    return true;
                }

                @Override
                public void onFinish() {
                    if (amountOfClaimed >= 1) {

                        if (!forFaction.isSystemFaction()) {
                            Records.getInstance().addRecord(forFaction, FactionAction.CLAIM, new FactionClaimAction(context.player, true, fLocations));
                        }

                        TL.COMMAND_CLAIM_FINISH.send(context.player, new Refactor("<amount>", String.valueOf(amountOfClaimed)), new Refactor("<faction>", forFaction.getTag()));
                    }
                }
            };
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CLAIM_DESCRIPTION;
    }

}
