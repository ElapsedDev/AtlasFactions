package com.massivecraft.factions.commands;

import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CoordinationSettings;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.coordination.Alert;
import com.massivecraft.factions.modules.coordination.Coordination;
import com.massivecraft.factions.modules.coordination.FactionNotices;
import com.massivecraft.factions.modules.coordination.Waypoint;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.util.Times;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class CmdCoordination extends FCommand {

    private final Permission action;
    private final TL description;

    CmdCoordination(Permission action, TL description, String alias) {
        this.action = action;
        this.description = description;
        addAlias(alias);
        CommandRequirements.Builder builder = new CommandRequirements.Builder(action).memberOnly();
        if (action == Permission.ALERT) {
            requiredArgs.add("message");
            builder.noErrorOnManyArgs();
        }
        requirements = builder.build();
    }

    public boolean available(CommandContext context) {
        CoordinationSettings settings = AtlasConfig.getInstance().getCoordination();
        return settings.available(action) && (settings.isIncludeAlts() || !context.fPlayer.isAlt());
    }

    @Override
    public void perform(CommandContext context) {
        String path = getAliases().get(0);
        if (action == Permission.RALLY_SET || action == Permission.RALLY_CLEAR) path = "rally " + path;
        if (!available(context) || !(context.faction instanceof MemoryFaction) || !context.faction.isNormal()
                || !CommandRestrictions.allows(context, path)) {
            TL.GENERIC_COMMANDDISABLED.send(context.player);
            return;
        }
        CoordinationSettings settings = AtlasConfig.getInstance().getCoordination();
        MemoryFaction faction = (MemoryFaction) context.faction;
        Coordination state = faction.getCoordination();
        long now = GameTime.millis();
        if (action == Permission.RALLY) {
            FactionNotices.showRally(context.player, state.rally(now), now, settings);
            return;
        }
        UUID actor = context.player.getUniqueId();
        String name = context.player.getName();
        Alert alert = null;
        if (action == Permission.ALERT || action == Permission.PANIC) {
            boolean panic = action == Permission.PANIC;
            String message = panic ? "" : message(context, settings);
            alert = new Alert(panic ? Alert.Kind.PANIC : Alert.Kind.ALERT, actor, name, message, now);
            if (!alert.isValid()) {
                TL.COMMAND_ALERT_INVALID.send(context.player, new Refactor("<limit>", settings.getMaxLength()));
                return;
            }
        }
        Waypoint point = null;
        if (action != Permission.ALERT && action != Permission.RALLY_CLEAR) {
            int seconds = action == Permission.RALLY_SET ? settings.getRallySeconds() : settings.getPingSeconds();
            point = new Waypoint(context.player.getLocation(), now + TimeUnit.SECONDS.toMillis(seconds));
        }
        long remaining;
        boolean empty;
        synchronized (state) {
            if (context.fPlayer.getFaction() != faction) return;
            empty = action == Permission.RALLY_CLEAR && state.rally(now) == null;
            remaining = empty ? 0 : state.claim(action, actor, settings.getRules().get(action).getCooldown(), now);
            if (!empty && remaining == 0) {
                if (alert != null) state.record(alert, settings.getHistoryLimit());
                else if (action == Permission.PING) state.setPing(point);
                else state.setRally(point);
            }
        }
        if (empty) {
            TL.COMMAND_RALLY_EMPTY.send(context.player);
        } else if (remaining > 0) {
            TL.COMMAND_ALERT_COOLDOWN.send(context.player,
                    new Refactor("<time>", Times.getDurationBreakdown(((remaining + 999) / 1000) * 1000)));
        } else {
            if (alert != null) FactionNotices.alert(faction, settings, alert, point);
            else FactionNotices.location(faction, settings, action, name, point);
            TL.COMMAND_ALERT_SENT.send(context.player);
        }
    }

    private String message(CommandContext context, CoordinationSettings settings) {
        String text = String.join(" ", context.args).trim();
        if (text.startsWith("#")) return settings.getPresets().get(text.substring(1).toLowerCase(Locale.ROOT));
        return settings.isCustomMessages() && text.length() <= settings.getMaxLength() ? text : null;
    }

    @Override
    public TL getUsageTranslation() {
        return description;
    }
}
