package com.massivecraft.factions.modules.duties;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.DutySettings;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.ActivityMetric;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.duties.Duty.Kind;
import com.massivecraft.factions.modules.duties.Duty.State;
import com.massivecraft.factions.modules.duties.DutyBoard.Action;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public final class Duties {

    private Duties() {
    }

    public static boolean member(Faction faction, FPlayer player) {
        return player != null && faction instanceof MemoryFaction && faction.isNormal()
                && !player.isAlt() && player.getFaction() == faction;
    }

    public static boolean manage(CommandContext context) {
        DutySettings rules = AtlasConfig.getInstance().getDuties();
        return rules.isEnabled() && member(context.faction, context.fPlayer)
                && context.fPlayer.getRole().isAtLeast(Role.fromString(rules.getManageRole()))
                && Permission.TASKS_MANAGE.has(context.player);
    }

    public static boolean reports(CommandContext context) {
        DutySettings rules = AtlasConfig.getInstance().getDuties();
        return rules.reportsEnabled() && member(context.faction, context.fPlayer)
                && context.fPlayer.getRole().isAtLeast(Role.fromString(rules.getReportRole()))
                && Permission.ATTENDANCE_TEAM.has(context.player);
    }

    public static void track(Faction faction, FPlayer player, Kind kind, int units) {
        Runnable notice = credit(faction, player, kind, units, GameTime.millis());
        if (notice != null) notice.run();
    }

    public static Runnable credit(Faction faction, FPlayer player, Kind kind, int units, long acceptedAt) {
        return credit(faction, player, kind, units, acceptedAt, null);
    }

    // Compound actions collect all XP sources before evaluating quests. Send notices after unlocking.
    public static Runnable credit(Faction faction, FPlayer player, Kind kind, int units, long acceptedAt,
                                  Map<ProgressSource, Integer> credits) {
        DutySettings rules = AtlasConfig.getInstance().getDuties();
        if (!rules.isEnabled() || !rules.isTracking() || !(faction instanceof MemoryFaction)) return null;
        DutyBoard board = ((MemoryFaction) faction).getDuties();
        if (board.empty()) return null;
        Runnable notification;
        synchronized (faction) {
            if (!member(faction, player) || FactionsPlugin.getInstance().isLocked()
                    || rules != AtlasConfig.getInstance().getDuties()) return null;
            Duty result = board.credit(player.getId(), kind, units, acceptedAt);
            if (result == null || result.getCompleted() == 0) return null;
            notification = reward(faction, player, rules, acceptedAt, credits);
        }
        return () -> {
            if (notification != null) notification.run();
            publish(faction, GatewayEvent.TASK_COMPLETED, 1);
        };
    }

    public static boolean act(CommandContext context, Duty selected, Action action) {
        DutySettings rules = AtlasConfig.getInstance().getDuties();
        if (!rules.isEnabled() || selected == null || !member(context.faction, context.fPlayer)
                || selected.getKind() == Kind.EVENT && !rules.eventsEnabled()) return false;
        MemoryFaction faction = (MemoryFaction) context.faction;
        FPlayer owner = null;
        for (FPlayer member : faction.getFPlayers()) {
            if (member.getId().equals(selected.getMember())) owner = member;
        }
        boolean manager = manage(context);
        Runnable notification = null;
        synchronized (faction) {
            long now = GameTime.millis();
            if (!member(faction, owner) || !member(faction, context.fPlayer)
                    || !faction.getDuties().act(selected, action, context.fPlayer.getId(), manager, now)) {
                return false;
            }
            if (action == Action.APPROVE) notification = reward(faction, owner, rules, now, null);
        }
        if (notification != null) notification.run();
        switch (action) {
            case APPROVE: publish(faction, GatewayEvent.TASK_COMPLETED, 1); break;
            case SUBMIT: publish(faction, GatewayEvent.TASK_SUBMITTED, 1); break;
            case RETURN: publish(faction, GatewayEvent.TASK_RETURNED, 1); break;
            case CANCEL: publish(faction, GatewayEvent.TASK_CANCELLED, 1); break;
            case CHECKIN: publish(faction, GatewayEvent.EVENT_CHECKED_IN, 1); break;
        }
        return true;
    }

    private static Runnable reward(Faction faction, FPlayer player, DutySettings rules, long now,
                                   Map<ProgressSource, Integer> credits) {
        if (!rules.isRewards() || !member(faction, player)) return null;
        MemberActivity.record(faction, player.getId(), false, ActivityMetric.TASKS, 1, now);
        if (credits == null) return Progression.credit(faction, player, ProgressSource.TASKS, 1, now);
        credits.put(ProgressSource.TASKS, 1);
        return null;
    }

    public static void publish(Faction faction, GatewayEvent event, int count) {
        DutySettings rules = AtlasConfig.getInstance().getDuties();
        if (rules.isEnabled() && rules.isGateway()) GatewayBridge.publish(faction, event, "", Integer.toString(count));
    }

    public static boolean inactive(FPlayer member, DutySettings rules, long now) {
        return member != null && !member.isAlt() && rules.getInactiveDays() > 0 && !member.isOnline()
                && member.getLastLoginTime() > 0 && member.getLastLoginTime() <= now - TimeUnit.DAYS.toMillis(rules.getInactiveDays());
    }

    public static void remind(MemoryFaction faction, DutySettings rules, long now) {
        DutyBoard board = faction.getDuties();
        boolean due = !board.empty() && board.reminderDue(now, rules.getReminderMinutes());
        long batch = rules.reportsEnabled() && rules.getInactiveDays() > 0 ? board.pollInactivity(now) : 0;
        if (!due && batch == 0) return;
        Set<String> pending = new HashSet<>();
        if (due) {
            for (Duty row : board.entries()) {
                if (row.state(now) == State.OPEN && (row.getKind() != Kind.EVENT || rules.eventsEnabled())) {
                    pending.add(row.getMember());
                }
            }
        }
        int count = 0;
        if (batch != 0) {
            for (FPlayer member : faction.getFPlayers()) {
                if (member(faction, member) && inactive(member, rules, now)) count++;
            }
        }
        if (pending.isEmpty() && count == 0) return;
        int away = count;
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        for (FPlayer member : faction.getFPlayers()) {
            boolean hasDuty = pending.contains(member.getId());
            if (!hasDuty && away == 0) continue;
            Player recipient = member.getPlayer();
            if (recipient == null) continue;
            plugin.getTaskScheduler().runForEntity("duties-" + member.getId(), recipient, () -> {
                if (!recipient.isOnline() || !member(faction, member) || plugin.isLocked()
                        || rules != AtlasConfig.getInstance().getDuties()) return;
                CommandContext context = new CommandContext(recipient, Collections.emptyList(), "f");
                CommandRestrictions restrictions = CommandRestrictions.forPlayer(recipient, member);
                if (hasDuty && Permission.TASKS.has(recipient) && restrictions.allows("f", "tasks")) {
                    TL.DUTY_REMINDER.send(recipient);
                }
                if (away > 0 && reports(context) && Permission.ATTENDANCE.has(recipient)
                        && restrictions.allows("f", "attendance team")
                        && board.acknowledgeInactivity(batch, GameTime.millis())) {
                    TL.DUTY_INACTIVE.send(recipient, new Refactor("<count>", away), new Refactor("<days>", rules.getInactiveDays()));
                }
            });
        }
    }
}
