package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.util.Times;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

final class CheckReminders {

    private CheckReminders() {
    }

    static void tick(Faction faction) {
        if (!(faction instanceof MemoryFaction) || !faction.isNormal()) return;
        DefenseChecks checks = ((MemoryFaction) faction).getDefenseChecks();
        AtlasConfig config = AtlasConfig.getInstance();
        CheckSettings settings = config.getChecks();
        long now = GameTime.millis();
        boolean grace = config.getFaction().isGrace();
        poll(faction, checks, CheckType.WALLS, settings, grace, now);
        poll(faction, checks, CheckType.BUFFERS, settings, grace, now);
    }

    private static void poll(Faction faction, DefenseChecks checks, CheckType type, CheckSettings settings,
                             boolean grace, long now) {
        boolean paused = type.paused(faction, settings, grace) || FactionsPlugin.getInstance().isLocked();
        CheckSettings.Rules rules = type.rules(settings);
        DefenseChecks.Status notice = checks.poll(type, rules, paused, now);
        if (notice == null) return;

        FactionsPlugin plugin = FactionsPlugin.getInstance();
        AtomicBoolean announced = new AtomicBoolean();
        Runnable overdue = () -> {
            if (notice.getRemaining() != 0 || !announced.compareAndSet(false, true)) return;
            GatewayBridge.publish(faction, type == CheckType.WALLS ? GatewayEvent.WALLS_OVERDUE
                    : GatewayEvent.BUFFERS_OVERDUE, "", "");
        };
        Set<FPlayer> recipients = faction.getFPlayersWhereOnline(true);
        if (recipients.isEmpty()) {
            if (checks.acknowledge(type, notice)) overdue.run();
            return;
        }
        AtomicInteger remaining = new AtomicInteger(recipients.size());
        String path = "check " + type.getCommand();
        for (FPlayer member : recipients) {
            Player player = member.getPlayer();
            if (player == null) continue;
            String task = "check-" + type.getCommand() + "-" + member.getId();
            plugin.getTaskScheduler().runForEntity(task, player, () -> {
                AtlasConfig config = AtlasConfig.getInstance();
                if (settings != config.getChecks() || plugin.isLocked() || !player.isOnline()
                        || type.paused(faction, settings, config.getFaction().isGrace())) return;
                CommandContext context = new CommandContext(player, Collections.emptyList(), "f");
                if (context.faction != faction
                        || !plugin.getBaseCommand().cmdCheck.requirements.computeRequirements(context, false)
                        || !CommandRestrictions.forPlayer(player, context.fPlayer).allows(context.alias, path)) {
                    // An entirely ineligible audience should not trigger a retry every second.
                    if (remaining.decrementAndGet() == 0 && checks.acknowledge(type, notice)) overdue.run();
                    return;
                }
                if (!checks.acknowledge(type, notice)) return;
                overdue.run();
                TL message = notice.getRemaining() == 0 ? TL.COMMAND_CHECK_OVERDUE : TL.COMMAND_CHECK_REMINDER;
                message.send(player, new Refactor("<type>", config.getMenu().checkLabel(type)),
                        new Refactor("<command>", type.getCommand()),
                        new Refactor("<time>", Times.getDurationBreakdown(notice.getRemaining())));
            });
        }
    }
}
