package com.massivecraft.factions.commands.roles;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRoleAction;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;

import java.util.UUID;

public class FPromoteCommand extends FCommand {

    public int relative = 0;

    public FPromoteCommand() {
        super();
        this.requiredArgs.add("player");

        this.requirements = new CommandRequirements.Builder(Permission.PROMOTE)
                .playerOnly()
                .memberOnly()
                .withAction(PermissableAction.PROMOTE)
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        FPlayer target = context.argAsFPlayer(0, null, false);

        if (target == null) {
            TL.GENERIC_NOPLAYERFOUND.send(context.player, new Refactor("<player>", context.argAsString(0)));
            return;
        }

        if (!target.getFaction().equals(context.faction)) {
            TL.COMMAND_PROMOTE_WRONGFACTION.send(context.player, new Refactor("<player>", target.getName()));
            return;
        }

        Role current = target.getRole();
        Role promotion = Role.getRelative(current, +relative);

        // Now it ain't that messy
        if (!context.fPlayer.isAdminBypassing()) {
            if (target == context.fPlayer) {
                TL.COMMAND_PROMOTE_NOTSELF.send(context.player);
                return;
            }
            // Don't allow people to manage role of their same rank
            if (context.fPlayer.getRole() == current) {
                TL.COMMAND_PROMOTE_NOT_SAME.send(context.player);
                return;
            }
            // Don't allow people to promote people to their same or higher rank.
            if (context.fPlayer.getRole().value <= promotion.value) {
                TL.COMMAND_PROMOTE_NOT_ALLOWED.send(context.player);
                return;
            }
        }

        if (promotion == null) {
            TL.COMMAND_PROMOTE_NOTTHATPLAYER.send(context.player);
            return;
        }

        // Don't allow people to promote people to their same or higher rnak.
        if (context.fPlayer.getRole().value <= promotion.value) {
            TL.COMMAND_PROMOTE_NOT_ALLOWED.send(context.player);
            return;
        }

        String action = relative > 0 ? TL.COMMAND_PROMOTE_PROMOTED.toString() : TL.COMMAND_PROMOTE_DEMOTED.toString();

        // Success!
        Records.getInstance().addRecord(context.faction, FactionAction.ROLE, new FactionRoleAction(context.player, Bukkit.getOfflinePlayer(UUID.fromString(target.getId())), promotion));
        target.setRole(promotion);
        if (target.isOnline()) {
            TL.COMMAND_PROMOTE_TARGET.send(target, new Refactor("<action>", action), new Refactor("<role>", promotion.nicename));
        }

        TL.COMMAND_PROMOTE_SUCCESS.send(context.player, new Refactor("<action>", action), new Refactor("<player>", target.getName()), new Refactor("<role>", promotion.nicename));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_PROMOTE_DESCRIPTION;
    }

}