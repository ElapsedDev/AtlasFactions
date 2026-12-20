package com.massivecraft.factions.modules.recruitment;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.commands.roster.CmdInvite;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RecruitmentSettings;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.recruitment.Application.Status;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.persist.MemoryFPlayers;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public final class Recruitment {

    private Recruitment() {
    }

    public static RecruitmentDirectory directory() {
        return ((MemoryFPlayers) FPlayers.getInstance()).recruitment();
    }

    public static boolean manager(CommandContext context) {
        RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
        // Access is shared by player invitations and faction listings. Each route checks its own switch.
        return rules.isEnabled() && context.faction instanceof MemoryFaction && context.faction.isNormal()
                && context.fPlayer.getFaction() == context.faction && !context.fPlayer.isAlt()
                && context.fPlayer.getRole().isAtLeast(Role.fromString(rules.getManageRole()))
                && Permission.RECRUIT_MANAGE.has(context.player) && Permission.INVITE.has(context.player)
                && FactionsPlugin.getInstance().getBaseCommand().cmdInvite.requirements.computeRequirements(context, false);
    }

    public static boolean eligible(MemoryFPlayer player, Faction team) {
        return !player.hasFaction() && !player.isAlt() && team.isNormal()
                && Factions.getInstance().getFactionById(team.getId()) == team
                && !team.isBanned(player) && !team.isInvited(player) && !team.altInvited(player);
    }

    public static boolean submit(MemoryFPlayer player, MemoryFaction team, List<String> answers) {
        RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
        Listing listing = team.getRecruitment();
        Candidate candidate = player.getCandidate();
        // Reserve the inbox slot and the applicant's personal slot in a fixed order.
        synchronized (listing) {
            long now = GameTime.millis();
            if (!listing.visible(now) || directory().inbox(team, now).size() >= rules.getInboxLimit()) return false;
            synchronized (candidate) {
                List<Application> previous = candidate.history();
                if (!eligible(player, team) || !candidate.submit(team, rules, answers, now)) return false;
                directory().index(player, previous);
            }
        }
        publish(team, GatewayEvent.APPLICATION_RECEIVED, "");
        if (rules.isNotifications()) {
            for (FPlayer member : team.getFPlayersWhereOnline(true)) {
                Player recipient = member.getPlayer();
                if (recipient == null) continue;
                FactionsPlugin plugin = FactionsPlugin.getInstance();
                plugin.getTaskScheduler().runForEntity("application-" + member.getId(), recipient, () -> {
                    if (!recipient.isOnline() || plugin.isLocked() || rules != AtlasConfig.getInstance().getRecruitment()) return;
                    CommandContext context = new CommandContext(recipient, Collections.emptyList(), "f");
                    if (context.faction == team && manager(context) && Permission.APPLICATIONS.has(recipient)
                            && candidate.pending(Application.key(team), GameTime.millis()) != null) {
                        TL.RECRUIT_INCOMING.send(recipient, new Refactor("<player>", player.getRecruitmentName()));
                    }
                });
            }
        }
        return true;
    }

    public static boolean invite(CommandContext context, MemoryFPlayer player) {
        return invite(context, player, null);
    }

    private static boolean invite(CommandContext context, MemoryFPlayer player, Application selected) {
        CmdInvite command = FactionsPlugin.getInstance().getBaseCommand().cmdInvite;
        if (!manager(context) || !command.isFeatureEnabled() || !CommandRestrictions.forPlayer(context.player, context.fPlayer)
                .allows(context.alias, "invite " + player.getRecruitmentName())) return false;

        return command.invite(context, player, () -> {
            RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
            Candidate candidate = player.getCandidate();
            long now = GameTime.millis();
            if (!eligible(player, context.faction)) return false;
            return selected == null ? rules.playersEnabled() && candidate.profile().visible(now)
                    : rules.applicationsEnabled() && candidate.pending(Application.key(context.faction), now) == selected;
        });
    }

    public static boolean decide(CommandContext context, MemoryFPlayer player, Application selected, Status next, String note) {
        RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
        if (!rules.applicationsEnabled() || !manager(context)) return false;
        Candidate candidate = player.getCandidate();
        Application entry;
        synchronized (candidate) {
            long now = GameTime.millis();
            entry = candidate.pending(Application.key(context.faction), now);
            if (entry == null || (selected != null && selected != entry) || player.hasFaction()) return false;
            if (note != null) {
                return rules.isNotes() && Listing.plain(note, rules.getTextLimit())
                        && candidate.review(entry, entry.getStatus(), note, now);
            }
            if (next == entry.getStatus() || next == null) return false;
            if (next != Status.INVITED && !candidate.review(entry, next, entry.getNote(), now)) return false;
        }
        if (next == Status.INVITED) return invite(context, player, entry);
        notifyDecision(context.faction, player, next);
        return true;
    }

    public static void notifyDecision(Faction faction, FPlayer player, Status next) {
        RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
        if (!rules.applicationsEnabled()) return;
        publish(faction, GatewayEvent.APPLICATION_UPDATED, next.name());
        Player recipient = player.getPlayer();
        if (recipient != null && rules.isNotifications()) {
            String tag = faction.getTag();
            FactionsPlugin.getInstance().getTaskScheduler().runForEntity("application-result-" + player.getId(), recipient, () -> {
                if (recipient.isOnline() && rules == AtlasConfig.getInstance().getRecruitment()) {
                    TL.RECRUIT_DECISION.send(recipient, new Refactor("<tag>", tag), new Refactor("<status>", next.name()));
                }
            });
        }
    }

    public static void publish(Faction faction, GatewayEvent event, String detail) {
        RecruitmentSettings rules = AtlasConfig.getInstance().getRecruitment();
        if (rules.factionsEnabled() && rules.isGateway()) GatewayBridge.publish(faction, event, "", detail);
    }
}
