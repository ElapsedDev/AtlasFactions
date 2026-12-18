package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.*;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRotationAction;
import com.massivecraft.factions.event.FPlayerJoinEvent;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;

import java.util.logging.Level;

public class CmdJoin extends FCommand {

    public CmdJoin() {
        super();
        addAlias("join");
        this.requiredArgs.add("faction name");
        this.optionalArgs.put("player", "you");

        this.requirements = new CommandRequirements.Builder(Permission.JOIN)
                .playerOnly()
                .build();
    }

    boolean automated = true;

    @Override
    public void perform(CommandContext context) {
        Faction faction = context.argAsFaction(0);

        if (faction == null) {
            return;
        }

        FPlayer fplayer = context.argAsBestFPlayerMatch(1, context.fPlayer, false);
        boolean samePlayer = fplayer == context.fPlayer;
        boolean bypassing = context.fPlayer.isAdminBypassing() || Permission.JOIN_ANY.has(context.sender, false);
        boolean triggered = false;

        if (!samePlayer && !Permission.JOIN_OTHERS.has(context.sender, false) && !bypassing) {
            TL.COMMAND_JOIN_CANNOTFORCE.send(context.player);
            return;
        }

        if (!faction.isNormal() && !bypassing) {
            TL.COMMAND_JOIN_SYSTEMFACTION.send(context.player);
            return;
        }

        if (faction == fplayer.getFaction() && !bypassing) {
            TL.COMMAND_JOIN_ALREADYMEMBER.send(context.player, new Refactor("<player>", fplayer.describeTo(context.fPlayer, true)), new Refactor("<status>",(samePlayer ? "are" : "is")), new Refactor("<faction>", faction.getTag(context.fPlayer)));
            return;
        }

        if (Conf.factionMemberLimit > 0 && faction.getFPlayers().size() >= getFactionMemberLimit(faction) && !bypassing) {
            if (automated) {
                triggered = true;
            } else {
                TL.COMMAND_JOIN_ATLIMIT.send(context.player, new Refactor("<faction>", faction.getTag(context.fPlayer)), new Refactor("<limit>", getFactionMemberLimit(faction)), new Refactor("<player>", fplayer.describeTo(context.fPlayer, false)));
                return;
            }
        }

        if (fplayer.hasFaction() && !bypassing) {
            TL.COMMAND_JOIN_INOTHERFACTION.send(context.player, new Refactor("<player>", fplayer.describeTo(context.fPlayer, true)), new Refactor("<status>", (samePlayer ? "your" : "their")));
            return;
        }

        if (!Conf.canLeaveWithNegativePower && fplayer.getPower() < 0 && !bypassing) {
            TL.COMMAND_JOIN_NEGATIVEPOWER.send(context.player, new Refactor("<player>", fplayer.describeTo(context.fPlayer, true)));
            return;
        }

        if (!(faction.getOpen() || faction.isInvited(fplayer) || context.fPlayer.isAdminBypassing() || Permission.JOIN_ANY.has(context.sender, false))) {
            TL.COMMAND_JOIN_REQUIRESINVITATION.send(context.player);
            if (samePlayer) {
                TL.COMMAND_JOIN_ATTEMPTEDJOIN.send(faction, new Refactor("<player>", fplayer.describeTo(faction, true)));
            }
            return;
        }

        int altLimit = faction.getUpgrade(UpgradeType.ALTS).getExpansion();

        if (altLimit > 0 && faction.getAltPlayers().size() >= altLimit && !faction.altInvited(context.fPlayer) && !bypassing) {
            TL.COMMAND_JOIN_ATLIMIT.send(context.player, new Refactor("<faction>", faction.getTag(context.fPlayer)), new Refactor("<limit>", altLimit), new Refactor("<player>", fplayer.describeTo(context.fPlayer, false)));
            return;
        }

        // Check for ban
        if (!bypassing && faction.isBanned(context.fPlayer)) {
            TL.COMMAND_JOIN_BANNED.send(context.player, new Refactor("<faction>", faction.getTag(context.fPlayer)));
            return;
        }

        if (!AtlasConfig.getInstance().getFaction().isGrace() && !faction.getRoster().containsKey(context.player.getUniqueId().toString()) && !bypassing) {
            TL.COMMAND_JOIN_NOTINROSTER.send(context.player);
            return;
        }

        // trigger the join event (cancellable)
        FPlayerJoinEvent joinEvent = new FPlayerJoinEvent(FPlayers.getInstance().getByPlayer(context.player), faction, FPlayerJoinEvent.PlayerJoinReason.COMMAND);
        Bukkit.getServer().getPluginManager().callEvent(joinEvent);

        if (joinEvent.isCancelled()) {
            return;
        }

        if (automated && triggered) {

            FPlayer player = null;

            int onlineMembers = faction.getFPlayersWhereOnline(true).size();
            int memberList = getFactionMemberLimit(faction);

            if (onlineMembers >= memberList) {
                TL.COMMAND_JOIN_NO_OPEN_SLOTS.send(context.player);
                return;
            }

            for (FPlayer fPlayer : faction.getFPlayers()) {

                if (fPlayer.isOnline()) continue;

                player = fPlayer;
                break;
            }

            if (player == null) return;

            faction.deinvite(player);
            player.resetFactionData();
        }

        TL.COMMAND_JOIN_SUCCESS.send(context.player, new Refactor("<player>", fplayer.describeTo(context.fPlayer, true)), new Refactor("<faction>", faction.getTag(context.fPlayer)));

        if (!samePlayer) {
            TL.COMMAND_JOIN_MOVED.send(fplayer, new Refactor("<player>", context.fPlayer.describeTo(fplayer, true)), new Refactor("<faction>", faction.getTag(fplayer)));
        }

        TL.COMMAND_JOIN_JOINED.send(faction, new Refactor("<player>", fplayer.describeTo(faction, true)));

        fplayer.resetFactionData();

        if (faction.altInvited(fplayer)) {
            if (!faction.isSystemFaction()) Records.getInstance().addRecord(faction, FactionAction.ROTATION, new FactionRotationAction(null, context.player, FactionRotationAction.RotationReason.INVITATION, FactionRotationAction.RotationGroup.ALT));
            fplayer.setFaction(faction, true);
        } else {
            if (!faction.isSystemFaction()) Records.getInstance().addRecord(faction, FactionAction.ROTATION, new FactionRotationAction(null, context.player, FactionRotationAction.RotationReason.INVITATION, FactionRotationAction.RotationGroup.FACTION));
            fplayer.setFaction(faction, false);
        }

        faction.deinvite(fplayer);
        MemoryFPlayer.assignInitialRole(fplayer, faction.getDefaultRole());

        if (Conf.logFactionJoin) {
            if (samePlayer) {
                TL.print(Level.INFO, TL.COMMAND_JOIN_JOINEDLOG.toString(), new Refactor("<player>", fplayer.getName()), new Refactor("<faction>", faction.getTag()));
            } else {
                TL.print(Level.INFO, TL.COMMAND_JOIN_MOVEDLOG.toString(), new Refactor("<player>", context.fPlayer.getName()), new Refactor("<target>", fplayer.getName()), new Refactor("<faction>", faction.getTag()));
            }
        }
    }

    private int getFactionMemberLimit(Faction faction) {
        return Conf.factionMemberLimit;
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_JOIN_DESCRIPTION;
    }
}
