package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.*;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionClaimAction;
import com.massivecraft.factions.event.LandUnclaimEvent;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.SpiralTask;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;


public class CmdUnclaim extends FCommand {

    public CmdUnclaim() {
        addAlias("unclaim");
        addAlias("declaim");

        this.optionalArgs.put("radius", "1");
        this.optionalArgs.put("faction", "yours");

        this.requirements = new CommandRequirements.Builder(Permission.UNCLAIM)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.UNCLAIM)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        if (context.args.size() == 2) {
            Faction target = context.argAsFaction(1);
            // Dont have to say anything since the argsAsFaction method will tell the player for me.
            if (target == null)  return;
            context.faction = target;
            if (context.faction != context.fPlayer.getFaction() && !context.fPlayer.isAdminBypassing()) {
                TL.COMMAND_UNCLAIM_WRONGFACTION.send(context.player);
                return;
            }
        }

        // Read and validate input
        int radius = context.argAsInt(0, 1); // Default to 1

        if (radius < 1) {
            TL.COMMAND_CLAIM_INVALIDRADIUS.send(context.player);
            return;
        }

        if (radius == 1) {
            // single chunk
            boolean success = unClaim(new FLocation(context.player), context);
            if (success) {
                TL.COMMAND_UNCLAIM_FINISH.send(context.player, new Refactor("<amount>", 1));
                Records.getInstance().addRecord(context.faction, FactionAction.CLAIM, new FactionClaimAction(context.player, false, new FLocation(context.player.getLocation())));
            }
        } else {
            // radius claim
            if (!Permission.CLAIM_RADIUS.has(context.sender, false)) {
                TL.COMMAND_CLAIM_DENIED.send(context.player);
                return;
            }

            new SpiralTask(new FLocation(context.player), radius) {
                private final int limit = Conf.radiusClaimFailureLimit - 1;
                private int failCount = 0;
                private int amountOfClaimed = 0;

                @Override
                public boolean work() {
                    boolean success = unClaim(currentFLocation(), context);
                    if (success) {
                        Records.getInstance().addRecord(context.faction, FactionAction.CLAIM, new FactionClaimAction(context.player, false, new FLocation(this.currentLocation())));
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
                    if(amountOfClaimed >= 1){
                        TL.COMMAND_UNCLAIM_FINISH.send(context.player, new Refactor("<amount>", amountOfClaimed));
                    }
                }
            };
        }
    }

    private boolean unClaim(FLocation target, CommandContext context) {
        Faction targetFaction = Board.getInstance().getFactionAt(target);
        if (targetFaction.isSafeZone()) {
            if (Permission.MANAGE_SAFE_ZONE.has(context.sender)) {
                Board.getInstance().removeAt(target);
                TL.COMMAND_UNCLAIM_SAFEZONE_SUCCESS.send(context.player);
                return true;
            } else {
                TL.COMMAND_UNCLAIM_SAFEZONE_NOPERM.send(context.player);
                return false;
            }
        } else if (targetFaction.isWarZone()) {
            if (Permission.MANAGE_WAR_ZONE.has(context.sender)) {
                Board.getInstance().removeAt(target);
                TL.COMMAND_UNCLAIM_WARZONE_SUCCESS.send(context.player);
                return true;
            } else {
                TL.COMMAND_UNCLAIM_WARZONE_NOPERM.send(context.player);
                return false;
            }
        }

        if (context.fPlayer.isAdminBypassing()) {
            LandUnclaimEvent unclaimEvent = new LandUnclaimEvent(target, targetFaction, context.fPlayer);
            Bukkit.getServer().getPluginManager().callEvent(unclaimEvent);
            if (unclaimEvent.isCancelled()) {
                return false;
            }

            Board.getInstance().removeAt(target);

            TL.COMMAND_UNCLAIM_UNCLAIMED.send(targetFaction, new Refactor("<player>", context.fPlayer.describeTo(targetFaction, true)));
            TL.COMMAND_UNCLAIM_UNCLAIMS.send(context.player);
            return true;
        }

        if (targetFaction.doesLocationHaveOwnersSet(target)
                && !targetFaction.isPlayerInOwnerList(context.fPlayer, target)) {
            TL.GENERIC_FPERM_OWNER_NOPERMISSION.send(context.player, new Refactor("<action>", "unclaim"));
            return false;
        }

        if (!context.assertHasFaction()) {
            TL.ACTIONS_NOFACTION.send(context.player);
            return false;
        }

        if (context.faction != targetFaction) {
            TL.COMMAND_UNCLAIM_WRONGFACTION.send(context.player);
            return false;
        }


        LandUnclaimEvent unclaimEvent = new LandUnclaimEvent(target, targetFaction, context.fPlayer);
        Bukkit.getServer().getPluginManager().callEvent(unclaimEvent);
        if (unclaimEvent.isCancelled()) {
            return false;
        }

        Board.getInstance().removeAt(target);

        return true;
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_UNCLAIM_DESCRIPTION;
    }

}
