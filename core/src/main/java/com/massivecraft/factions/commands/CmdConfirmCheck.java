package com.massivecraft.factions.commands;

import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.modules.duties.Duties;
import com.massivecraft.factions.modules.duties.Duty;
import com.massivecraft.factions.modules.progression.ProgressSource;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.util.Times;

import java.util.EnumMap;
import java.util.Map;

public final class CmdConfirmCheck extends FCommand {

    private final CheckType type;

    CmdConfirmCheck(CheckType type, Permission permission) {
        this.type = type;
        addAlias(type.getCommand());
        requirements = new CommandRequirements.Builder(permission).memberOnly()
                .withRole(Role.fromString(AtlasConfig.getInstance().getChecks().getRole())).build();
    }

    public boolean available() {
        CheckSettings settings = AtlasConfig.getInstance().getChecks();
        return settings.isEnabled() && type.rules(settings).isEnabled();
    }

    @Override
    public void perform(CommandContext context) {
        AtlasConfig config = AtlasConfig.getInstance();
        CheckSettings settings = config.getChecks();
        if (!available() || !(context.faction instanceof MemoryFaction) || !context.faction.isNormal()
                || !CommandRestrictions.allows(context, "check " + type.getCommand())) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }
        if (!type.accepts(context.faction, new FLocation(context.player), settings)) {
            TL message = type == CheckType.WALLS ? TL.COMMAND_CHECK_WALLS_LOCATION : TL.COMMAND_CHECK_BUFFERS_LOCATION;
            message.send(context.player, new Refactor("<radius>", settings.getBufferRadius()));
            return;
        }
        DefenseChecks checks = ((MemoryFaction) context.faction).getDefenseChecks();
        CheckSettings.Rules rules = type.rules(settings);
        if (type.paused(context.faction, settings, config.getFaction().isGrace())) {
            checks.status(type, rules, true, GameTime.millis());
            TL.COMMAND_CHECK_PAUSED.send(context.player);
            return;
        }
        long cooldown;
        Runnable dutyNotice = null;
        Runnable progressionNotice = null;
        // Match the JSON snapshot's faction-then-checks lock order. Publish only after the whole check is committed.
        synchronized (context.faction) {
            long now;
            synchronized (checks) {
                if (context.fPlayer.getFaction() != context.faction) return;
                now = GameTime.millis();
                String id = context.fPlayer.getId();
                cooldown = checks.confirm(type, id, rules.getCooldown(), settings.getHistoryLimit(), now);
                if (cooldown == 0) {
                    MemberActivity.record(context.faction, id, context.fPlayer.isAlt(), type.getMetric(), 1, now);
                }
            }
            if (cooldown == 0) {
                Map<ProgressSource, Integer> credits = new EnumMap<>(ProgressSource.class);
                dutyNotice = Duties.credit(context.faction, context.fPlayer,
                        type == CheckType.WALLS ? Duty.Kind.WALLS : Duty.Kind.BUFFERS, 1, now, credits);
                ProgressSource source = type == CheckType.WALLS ? ProgressSource.WALL_CHECKS : ProgressSource.BUFFER_CHECKS;
                progressionNotice = Progression.creditAction(context.faction, context.fPlayer, source, null, credits, now);
            }
        }
        if (cooldown == 0) {
            if (dutyNotice != null) dutyNotice.run();
            GatewayEvent event = type == CheckType.WALLS ? GatewayEvent.WALLS_CHECKED : GatewayEvent.BUFFERS_CHECKED;
            GatewayBridge.publish(context.faction, event, context.player.getName(),
                    "Next check in " + rules.getInterval() / 60000 + " min");
            if (progressionNotice != null) progressionNotice.run();
        }
        TL result = cooldown == 0 ? TL.COMMAND_CHECK_ACCEPTED : TL.COMMAND_CHECK_COOLDOWN;
        long duration = cooldown == 0 ? rules.getInterval() : ((cooldown + 999) / 1000) * 1000;
        result.send(context.player, new Refactor("<type>", config.getMenu().checkLabel(type)),
                new Refactor("<time>", Times.getDurationBreakdown(duration)));
    }

    @Override
    public TL getUsageTranslation() {
        return type == CheckType.WALLS ? TL.COMMAND_CHECK_WALLS_DESCRIPTION : TL.COMMAND_CHECK_BUFFERS_DESCRIPTION;
    }
}
