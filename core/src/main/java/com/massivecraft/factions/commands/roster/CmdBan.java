package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRotationAction;
import com.massivecraft.factions.event.FPlayerLeaveEvent;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.FactionBanInfo;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;

import java.util.logging.Level;

public class CmdBan extends FCommand {

    public CmdBan() {
        super();
        addAlias("ban");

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

        if (context.fPlayer == target) {
            // You may not ban yourself
            TL.COMMAND_BAN_SELF.send(context.player);
            return;
        } else if (target.getFaction() == context.faction && target.getRole().value >= context.fPlayer.getRole().value) {
            // You may not ban someone that has same or higher faction rank
            TL.COMMAND_BAN_INSUFFICIENTRANK.send(context.player, new Refactor("<player>", target.getName()));
            return;
        }

        for (FactionBanInfo banInfo : context.faction.getBannedPlayers()) {
            if (banInfo.getBanned().equals(target.getId())) {
                TL.COMMAND_BAN_ALREADYBANNED.send(context.player);
                return;
            }
        }


        // Ban the user.
        Records.getInstance().addRecord(context.faction, FactionAction.ROTATION, new FactionRotationAction(context.player, target.getPlayer(), FactionRotationAction.RotationReason.BAN, FactionRotationAction.RotationGroup.FACTION));
        context.faction.ban(target, context.fPlayer);
        context.faction.deinvite(target); // can't hurt

        // If in same Faction, lets make sure to kick them and throw an event.
        if (target.getFaction() == context.faction) {

            FPlayerLeaveEvent event = new FPlayerLeaveEvent(target, context.faction, FPlayerLeaveEvent.PlayerLeaveReason.BANNED);
            Bukkit.getServer().getPluginManager().callEvent(event);

            if (event.isCancelled()) {
                // if someone cancels a ban, we'll get people complaining here. So lets log it.
                TL.print(Level.WARNING, "Attempted to ban <player> but someone cancelled the kick event. This isn't good.", new Refactor("<player>", target.getName()));
                return;
            }

            // Didn't get cancelled so remove them and reset their invite.
            context.faction.removeFPlayer(target);
            target.resetFactionData();
        }

        // Lets inform the people!
        TL.COMMAND_BAN_TARGET.send(target, new Refactor("<faction>", context.faction.getTag(target.getFaction())));
        TL.COMMAND_BAN_BANNED.send(context.faction, new Refactor("<player>", context.fPlayer.getName()), new Refactor("<victim>", target.getName()));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_BAN_DESCRIPTION;
    }
}
