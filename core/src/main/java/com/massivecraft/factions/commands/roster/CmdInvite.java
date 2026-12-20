package com.massivecraft.factions.commands.roster;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRequirements;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionInviteAction;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.recruitment.Application;
import com.massivecraft.factions.modules.recruitment.Candidate;
import com.massivecraft.factions.modules.recruitment.Recruitment;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.message.AtlasMessage;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;

import java.util.UUID;
import java.util.function.BooleanSupplier;

public class CmdInvite extends FCommand {

    public CmdInvite() {
        super();
        addAlias("invite");
        addAlias("inv");

        this.requiredArgs.add("player name");

        this.addSubCommand(new CmdInviteList());

        this.requirements = new CommandRequirements.Builder(Permission.INVITE)
                .playerOnly()
                .withAction(PermissableAction.INVITE)
                .build();
    }

    @Override
    public void perform(CommandContext context) {

        FPlayer target = context.argAsBestFPlayerMatch(0);

        if (target == null) return;

        invite(context, target);
    }

    // Recruitment resolves a specific candidate. Do not run a second partial-name lookup.
    public boolean invite(CommandContext context, FPlayer target) {
        return invite(context, target, () -> true);
    }

    public boolean invite(CommandContext context, FPlayer target, BooleanSupplier stillEligible) {
        Candidate candidate = target instanceof MemoryFPlayer ? ((MemoryFPlayer) target).getCandidate() : null;
        boolean resolved = false;
        synchronized (candidate == null ? target : candidate) {
            if (!stillEligible.getAsBoolean() || !grant(context, target)) return false;
            if (candidate != null) {
                long now = GameTime.millis();
                Application entry = candidate.pending(Application.key(context.faction), now);
                resolved = entry != null && candidate.review(entry, Application.Status.INVITED, entry.getNote(), now);
            }
        }

        // Gateway snapshots also read candidates. Publish only after releasing the player lock.
        if (resolved) Recruitment.notifyDecision(context.faction, target, Application.Status.INVITED);
        announce(context, target);
        return true;
    }

    private boolean grant(CommandContext context, FPlayer target) {
        if (target.getFaction() == context.faction) {
            TL.COMMAND_INVITE_ALREADYMEMBER.send(context.player, new Refactor("<player>", target.getName()), new Refactor("<faction>", context.faction.getTag()));
            TL.GENERIC_YOUMAYWANT.send(context.player, new Refactor("<usage>", FCommand.getInstance().getUseageTemplate(context)));
            return false;
        }

        if (AtlasConfig.getInstance().getFaction().isRosterCommand() && !AtlasConfig.getInstance().getFaction().isGrace() && !context.faction.getRoster().containsKey(target.getId())) {
            TL.COMMAND_INVITE_NOINROSTER.send(context.player);
            return false;
        }

        OfflinePlayer player = Bukkit.getOfflinePlayer(UUID.fromString(target.getId()));
        synchronized (context.faction) {
            if (context.faction.isInvited(target)) {
                TL.COMMAND_INVITE_ALREADYINVITED.send(context.player, new Refactor("<player>", target.getName()));
                return false;
            }
            if (context.faction.isBanned(target)) {
                TL.COMMAND_INVITE_BANNED.send(context.player, new Refactor("<player>", target.getName()));
                return false;
            }
            context.faction.invite(target, context.fPlayer);
        }
        Records.getInstance().addRecord(context.faction, FactionAction.INVITE,
                new FactionInviteAction(context.player, player, true, false));
        return true;
    }

    private void announce(CommandContext context, FPlayer target) {
        // Send the invitation to the target player when online, otherwise just ignore
        if (target.isOnline()) {
            // Tooltips, colors, and commands only apply to the string immediately before it.
            AtlasMessage message = new AtlasMessage(context.fPlayer.describeTo(target, true))
                    .tooltip(TL.COMMAND_INVITE_CLICKTOJOIN.toString())
                    .command("/" + Conf.baseCommandAliases.get(0) + " join " + context.faction.getTag())
                    .then(TL.COMMAND_INVITE_INVITEDYOU.toString())
                    .color(ChatColor.YELLOW)
                    .tooltip(TL.COMMAND_INVITE_CLICKTOJOIN.toString())
                    .command("/" + Conf.baseCommandAliases.get(0) + " join " + context.faction.getTag())
                    .then(context.faction.describeTo(target)).tooltip(TL.COMMAND_INVITE_CLICKTOJOIN.toString())
                    .command("/" + Conf.baseCommandAliases.get(0) + " join " + context.faction.getTag());

            message.send(target.getPlayer());
        }

        TL.COMMAND_INVITE_INVITED.send(context.faction, new Refactor("<player>", context.fPlayer.describeTo(context.faction, true)), new Refactor("<victim>", target.describeTo(context.faction)));
    }

    @Override
    public TL getUsageTranslation() {
        return TL.COMMAND_INVITE_DESCRIPTION;
    }

}
