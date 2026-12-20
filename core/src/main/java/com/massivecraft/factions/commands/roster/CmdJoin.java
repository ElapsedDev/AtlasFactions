package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.event.FPlayerJoinEvent;
import com.massivecraft.factions.event.FPlayerLeaveEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRotationAction;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.Bukkit;

import java.util.UUID;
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

    @Override
    public void perform(CommandContext context) {
        Faction faction = context.argAsFaction(0);

        if (faction == null) {
            return;
        }

        FPlayer fplayer = context.args.size() > 1 ? context.argAsBestFPlayerMatch(1) : context.fPlayer;
        if (fplayer == null) return;
        boolean samePlayer = fplayer == context.fPlayer;
        boolean bypassing = context.fPlayer.isAdminBypassing() || Permission.JOIN_ANY.has(context.sender, false);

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

        if (fplayer.hasFaction() && !bypassing) {
            TL.COMMAND_JOIN_INOTHERFACTION.send(context.player, new Refactor("<player>", fplayer.describeTo(context.fPlayer, true)), new Refactor("<status>", (samePlayer ? "your" : "their")));
            return;
        }

        if (!Conf.canLeaveWithNegativePower && fplayer.getPower() < 0 && !bypassing) {
            TL.COMMAND_JOIN_NEGATIVEPOWER.send(context.player, new Refactor("<player>", fplayer.describeTo(context.fPlayer, true)));
            return;
        }

        if (!faction.getOpen() && !faction.isInvited(fplayer) && !bypassing) {
            TL.COMMAND_JOIN_REQUIRESINVITATION.send(context.player);
            if (samePlayer) {
                TL.COMMAND_JOIN_ATTEMPTEDJOIN.send(faction, new Refactor("<player>", fplayer.describeTo(faction, true)));
            }
            return;
        }

        boolean alt = faction.altInvited(fplayer);
        boolean personalAlt = alt && samePlayer && !bypassing;
        if (alt && !canAcceptAlt(context, personalAlt, true)) return;
        if (!bypassing && atCapacity(faction, alt) && (alt || !canRotate(faction, fplayer))) {
            TL.COMMAND_JOIN_ATLIMIT.send(context.player, new Refactor("<faction>", faction.getTag(context.fPlayer)),
                    new Refactor("<limit>", memberLimit(faction, alt)), new Refactor("<player>", fplayer.describeTo(context.fPlayer, false)));
            return;
        }

        // Check for ban
        if (!bypassing && faction.isBanned(fplayer)) {
            TL.COMMAND_JOIN_BANNED.send(context.player, new Refactor("<faction>", faction.getTag(context.fPlayer)));
            return;
        }

        if (!bypassing && !meetsRosterRequirement(faction, fplayer, samePlayer && alt)) {
            TL.COMMAND_JOIN_NOTINROSTER.send(context.player);
            return;
        }

        // trigger the join event (cancellable)
        FPlayerJoinEvent joinEvent = new FPlayerJoinEvent(fplayer, faction, FPlayerJoinEvent.PlayerJoinReason.COMMAND);
        Bukkit.getServer().getPluginManager().callEvent(joinEvent);

        if (joinEvent.isCancelled()) {
            return;
        }

        // Join listeners may change membership or reload the admission rules.
        if (alt && !canAcceptAlt(context, personalAlt, false)) return;
        if (!bypassing) {
            if (!stillEligible(faction, fplayer, alt, samePlayer)) return;
            if (atCapacity(faction, alt) && (alt || !rotateOfflineMember(faction, fplayer))) {
                TL.COMMAND_JOIN_NO_OPEN_SLOTS.send(context.player);
                return;
            }
        }

        TL.COMMAND_JOIN_SUCCESS.send(context.player, new Refactor("<player>", fplayer.describeTo(context.fPlayer, true)), new Refactor("<faction>", faction.getTag(context.fPlayer)));

        if (!samePlayer) {
            TL.COMMAND_JOIN_MOVED.send(fplayer, new Refactor("<player>", context.fPlayer.describeTo(fplayer, true)), new Refactor("<faction>", faction.getTag(fplayer)));
        }

        TL.COMMAND_JOIN_JOINED.send(faction, new Refactor("<player>", fplayer.describeTo(faction, true)));

        fplayer.resetFactionData();

        if (!faction.isSystemFaction()) {
            Records.getInstance().addRecord(faction, FactionAction.ROTATION, new FactionRotationAction(
                    null, samePlayer ? context.player : Bukkit.getOfflinePlayer(UUID.fromString(fplayer.getId())),
                    FactionRotationAction.RotationReason.INVITATION,
                    alt ? FactionRotationAction.RotationGroup.ALT : FactionRotationAction.RotationGroup.FACTION));
        }
        fplayer.setFaction(faction, alt);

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

    private int memberLimit(Faction faction, boolean alt) {
        return alt ? faction.getUpgrade(UpgradeType.ALTS).getExpansion() : Conf.factionMemberLimit;
    }

    private boolean atCapacity(Faction faction, boolean alt) {
        int limit = memberLimit(faction, alt);
        return limit > 0 && (alt ? faction.getAltPlayers().size() : faction.getSize()) >= limit;
    }

    private boolean stillEligible(Faction faction, FPlayer joining, boolean alt, boolean samePlayer) {
        return !joining.hasFaction() && !faction.isBanned(joining) && faction.altInvited(joining) == alt
                && (faction.getOpen() || faction.isInvited(joining))
                && meetsRosterRequirement(faction, joining, samePlayer && alt);
    }

    private boolean canAcceptAlt(CommandContext context, boolean personal, boolean inform) {
        if (!AtlasConfig.getInstance().getFaction().isAltCommand()) {
            if (inform) TL.GENERIC_COMMANDDISABLED.send(context.player);
            return false;
        }
        // Delegated moves use join.others. Personal invites follow the same rules as /f alt join.
        return !personal || FactionsPlugin.getInstance().getBaseCommand().cmdAlts.cmdAltJoin.requirements
                .computeRequirements(context, inform);
    }

    private boolean meetsRosterRequirement(Faction faction, FPlayer joining, boolean personalAlt) {
        return personalAlt || !AtlasConfig.getInstance().getFaction().isRosterCommand()
                || AtlasConfig.getInstance().getFaction().isGrace()
                || faction.getRoster().containsKey(joining.getId());
    }

    private boolean canRotate(Faction faction, FPlayer joining) {
        return AtlasConfig.getInstance().getFaction().isRosterCommand()
                && faction.getRoster().containsKey(joining.getId());
    }

    private boolean rotateOfflineMember(Faction faction, FPlayer joining) {
        if (!canRotate(faction, joining)) return false;
        for (FPlayer member : faction.getFPlayers()) {
            if (member.isOnline() || member.getRole() == Role.LEADER) continue;
            FPlayerLeaveEvent leave = new FPlayerLeaveEvent(member, faction, FPlayerLeaveEvent.PlayerLeaveReason.KICKED);
            Bukkit.getPluginManager().callEvent(leave);
            if (leave.isCancelled() || !stillEligible(faction, joining, false, false)) return false;
            if (!atCapacity(faction, false)) return true;
            if (member.isOnline() || member.getRole() == Role.LEADER || member.getFaction() != faction
                    || !canRotate(faction, joining)) return false;
            faction.deinvite(member);
            member.resetFactionData();
            return true;
        }
        return false;
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_JOIN_DESCRIPTION;
    }
}
