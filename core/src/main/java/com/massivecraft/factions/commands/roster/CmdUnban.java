package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

public class CmdUnban extends FCommand {

    public CmdUnban() {
        super();
        addAlias("unban");
        this.requiredArgs.add("target");

        this.requirements = new CommandRequirements.Builder(Permission.BAN)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.BAN)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        // Good on permission checks. Now lets just ban the player.
        FPlayer target = context.argAsFPlayer(0);
        if (target == null) {
            return; // the above method sends a message if fails to find someone.
        }

        if (target.getFaction() != context.fPlayer.getFaction()) {
            if (target.getFaction().getAccess(context.fPlayer, PermissableAction.BAN) != Access.ALLOW) {
                if (!context.fPlayer.isAdminBypassing()) {
                    TL.COMMAND_UNBAN_TARGET_IN_OTHER_FACTION.send(context.player, new Refactor("<player>", target.getName()));
                }
            }
        }

        if (!context.faction.isBanned(target)) {
            TL.COMMAND_UNBAN_NOTBANNED.send(context.player, new Refactor("<player>", target.getName()));
            return;
        }

        context.faction.unban(target);

        TL.COMMAND_UNBAN_UNBANNED.send(context.player, new Refactor("<player>", context.fPlayer.getName()), new Refactor("<victim>", target.getName()));
        TL.COMMAND_UNBAN_PLAYER.send(target, new Refactor("<faction>", context.faction.getTag(target)));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_UNBAN_DESCRIPTION;
    }
}
