package com.massivecraft.factions.commands.defaults;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionData;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.event.FactionRenameEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.structure.FactionTagReserve;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.util.MiscUtil;
import org.bukkit.Bukkit;

import java.util.ArrayList;

public class CmdTag extends FCommand {

    public CmdTag() {
        addAlias("tag");
        addAlias("rename");

        this.requiredArgs.add("faction tag");

        this.requirements = new CommandRequirements.Builder(Permission.TAG)
                .withAction(PermissableAction.TAG)
                .playerOnly()
                .memberOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {
        String tag = context.argAsString(0);

        // TODO does not first test cover selfcase?
        if (Factions.getInstance().isTagTaken(tag) && !MiscUtil.getComparisonString(tag).equals(context.faction.getComparisonTag())) {
            TL.COMMAND_TAG_TAKEN.send(context.player);
            return;
        }

        FactionTagReserve reservation = FactionData.getInstance().getTagReservation(tag);
        if (reservation != null && !context.player.getName().equalsIgnoreCase(reservation.getPlayer())) {
            TL.COMMAND_RESERVE_RESERVED.send(context.player);
            return;
        }

        ArrayList<String> errors = MiscUtil.validateTag(tag);

        if (errors.size() > 0) {
            TL.message(context.player, errors);
            return;
        }

        // trigger the faction rename event (cancellable)
        FactionRenameEvent renameEvent = new FactionRenameEvent(context.fPlayer, tag);
        Bukkit.getServer().getPluginManager().callEvent(renameEvent);
        if (renameEvent.isCancelled()) {
            return;
        }

        String oldtag = context.faction.getTag();
        context.faction.setTag(tag);
        if (reservation != null) FactionData.getInstance().removeReversedTag(reservation);

        // Inform
        for (FPlayer fplayer : FPlayers.getInstance().getOnlinePlayers()) {
            if (fplayer.getFactionId().equals(context.faction.getId())) {
                TL.COMMAND_TAG_FACTION.send(fplayer, new Refactor("<player>", context.fPlayer.describeTo(context.faction, true)), new Refactor("<tag>", context.faction.getTag(context.faction)));
                continue;
            }

            // Broadcast the tag change (if applicable)
            if (Conf.broadcastTagChanges) {
                Faction faction = fplayer.getFaction();
                TL.COMMAND_TAG_CHANGED.send(fplayer, new Refactor("<faction>", context.fPlayer.getColorTo(faction) + oldtag), new Refactor("<tag>", context.faction.getTag(faction)));
            }
        }
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_TAG_DESCRIPTION;
    }

}
