package com.massivecraft.factions.commands.defaults;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionData;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.event.FPlayerJoinEvent;
import com.massivecraft.factions.event.FactionCreateEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.FactionTagReserve;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.util.MiscUtil;
import org.bukkit.Bukkit;

import java.util.ArrayList;


public class CmdCreate extends FCommand {

    public CmdCreate() {
        super();
        addAlias("create");

        this.requiredArgs.add("faction tag");

        this.requirements = new CommandRequirements.Builder(Permission.CREATE)
                .playerOnly()
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        String tag = context.argAsString(0);

        // Checking if the player has a faction
        if (context.fPlayer.hasFaction()) {
            TL.COMMAND_CREATE_MUSTLEAVE.send(context.player);
            return;
        }

        // Checking if the tag already is taken
        if (Factions.getInstance().isTagTaken(tag)) {
            TL.COMMAND_CREATE_INUSE.send(context.player);
            return;
        }

        FactionTagReserve reservedFaction = FactionData.getInstance().getTagReservation(tag);
        if (reservedFaction != null && !context.player.getName().equalsIgnoreCase(reservedFaction.getPlayer())) {
            TL.COMMAND_RESERVE_RESERVED.send(context.player);
            return;
        }

        ArrayList<String> tagValidationErrors = MiscUtil.validateTag(tag);
        if (!tagValidationErrors.isEmpty()) {
            TL.message(context.player, tagValidationErrors);
            return;
        }

        // trigger the faction creation event (cancellable)
        FactionCreateEvent createEvent = new FactionCreateEvent(context.player, tag);
        Bukkit.getServer().getPluginManager().callEvent(createEvent);
        if (createEvent.isCancelled()) {
            return;
        }

        Faction faction = Factions.getInstance().createFaction();

        // TODO: Why would this even happen??? Auto increment clash??
        if (faction == null) {
            TL.COMMAND_CREATE_ERROR.send(context.player);
            return;
        }

        // finish setting up the Faction
        faction.setTag(tag);
        if (reservedFaction != null) FactionData.getInstance().removeReversedTag(reservedFaction);

        // trigger the faction join event for the creator
        FPlayerJoinEvent joinEvent = new FPlayerJoinEvent(FPlayers.getInstance().getByPlayer(context.player), faction, FPlayerJoinEvent.PlayerJoinReason.CREATE);
        Bukkit.getServer().getPluginManager().callEvent(joinEvent);
        // join event cannot be cancelled or you'll have an empty faction

        // Adding them to the roster
        faction.getRoster().put(context.player.getUniqueId().toString(), GameTime.millis());

        // finish setting up the FPlayer
        context.fPlayer.setFaction(faction, false);
        // We should consider adding the role just AFTER joining the faction.
        // That way we don't have to mess up deleting more stuff.
        // And prevent the user from being returned to NORMAL after deleting his old faction.
        context.fPlayer.setRole(Role.LEADER);
        if (AtlasConfig.getInstance().getFaction().isBroadcastCreation()) {
            for (FPlayer follower : FPlayers.getInstance().getOnlinePlayers()) {
                TL.COMMAND_CREATE_CREATED.send(follower, new Refactor("<player>", context.fPlayer.getName()), new Refactor("<faction>", faction.getTag(follower)));
            }
        }
        TL.COMMAND_CREATE_YOUSHOULD.send(context.player, new Refactor("<usage>", FCommand.getInstance().getUseageTemplate(context)));
        if (AtlasConfig.getInstance().getFaction().isPaypalCommand()) TL.COMMAND_MEDIA_PAYPAL_SET_CREATED.send(context.player);

        Records.getInstance().setupRecords(faction);
        ValueData.put(faction.getId(), new FactionValue(faction));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_CREATE_DESCRIPTION;
    }

}
