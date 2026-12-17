package com.massivecraft.factions.commands.claim;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;


public class CmdOwner extends FCommand {

    public CmdOwner() {
        super();
        addAlias("owner");
        this.optionalArgs.put("player name", "you");

        this.requirements = new CommandRequirements.Builder(Permission.OWNER)
                .withAction(PermissableAction.CLAIM)
                .playerOnly()
                .memberOnly()
                .build();
    }

    // TODO: Fix colors!

    @Override
    public void perform(CommandContext context) {
        boolean hasBypass = context.fPlayer.isAdminBypassing();

        if (!hasBypass && !context.assertHasFaction()) {
            return;
        }

        if (!Conf.ownedAreasEnabled) {
            TL.COMMAND_OWNER_DISABLED.send(context.player);
            return;
        }

        if (!hasBypass && !context.assertMinRole(Conf.ownedAreasModeratorsCanSet ? Role.MODERATOR : Role.LEADER)) {
            return;
        }

        FLocation flocation = new FLocation(context.fPlayer);

        Faction factionHere = Board.getInstance().getFactionAt(flocation);
        if (factionHere != context.faction) {
            if (!factionHere.isNormal()) {
                TL.COMMAND_OWNER_NOTCLAIMED.send(context.player);
                return;
            }

            if (!hasBypass) {
                TL.COMMAND_OWNER_WRONGFACTION.send(context.player);
                return;
            }
        }

        FPlayer target = context.argIsSet(0) ? context.argAsBestFPlayerMatch(0) : context.fPlayer;
        if (target == null) {
            return;
        }

        String playerName = target.getName();

        if (target.getFaction() != context.faction) {
            TL.COMMAND_OWNER_NOTMEMBER.send(context.player, new Refactor("<player>", playerName));
            return;
        }

        // if no player name was passed, and this claim does already have owners set, clear them
        if (context.args.isEmpty() && context.faction.doesLocationHaveOwnersSet(flocation)) {
            context.faction.clearClaimOwnership(flocation);
            TL.COMMAND_OWNER_CLEARED.send(context.player);
            return;
        }

        if (context.faction.isPlayerInOwnerList(target, flocation)) {
            context.faction.removePlayerAsOwner(target, flocation);
            TL.COMMAND_OWNER_REMOVED.send(context.player, new Refactor("<player>", playerName));
            return;
        }

        if (!hasBypass && Conf.ownedAreasLimitPerFaction > 0
                && !context.faction.doesLocationHaveOwnersSet(flocation)
                && context.faction.getCountOfClaimsWithOwners() >= Conf.ownedAreasLimitPerFaction) {
            TL.COMMAND_OWNER_LIMIT.send(context.player, new Refactor("<limit>", Conf.ownedAreasLimitPerFaction));
            return;
        }

        context.faction.setPlayerAsOwner(target, flocation);
        TL.COMMAND_OWNER_ADDED.send(context.player, new Refactor("<player>", playerName));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_OWNER_DESCRIPTION;
    }
}
