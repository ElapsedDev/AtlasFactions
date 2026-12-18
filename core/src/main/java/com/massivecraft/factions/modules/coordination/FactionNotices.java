package com.massivecraft.factions.modules.coordination;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.CommandRestrictions;
import com.massivecraft.factions.commands.FCommand;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CoordinationSettings;
import com.massivecraft.factions.gateway.GatewayBridge;
import com.massivecraft.factions.gateway.GatewayEvent;
import com.massivecraft.factions.menu.menus.SettingsMenu.FactionSettings;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.util.Times;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.function.Consumer;

public final class FactionNotices {

    private FactionNotices() {
    }

    public static void raidStarted(Faction defender) {
        CoordinationSettings settings = AtlasConfig.getInstance().getCoordination();
        if (!settings.isRaidStartAlerts() || !settings.available(Permission.ALERTS)
                || !(defender instanceof MemoryFaction) || FactionsPlugin.getInstance().isLocked()) return;
        MemoryFaction faction = (MemoryFaction) defender;
        Alert alert = new Alert(Alert.Kind.RAID, null, null, "", GameTime.millis());
        faction.getCoordination().record(alert, settings.getHistoryLimit());
        alert(faction, settings, alert, null);
    }

    public static void alert(MemoryFaction faction, CoordinationSettings settings, Alert alert, Waypoint position) {
        boolean panic = alert.getKind() == Alert.Kind.PANIC;
        boolean raid = alert.getKind() == Alert.Kind.RAID;
        GatewayBridge.publish(faction, GatewayEvent.valueOf(alert.getKind().name()), alert.getName(),
                panic ? coordinates(position) : alert.getMessage());
        deliver(faction, settings, context -> {
            if (!allowed(context, FactionsPlugin.getInstance().getBaseCommand().cmdAlerts)
                    || context.fPlayer.getSetting(panic ? FactionSettings.MUTE_PANIC : FactionSettings.MUTE_ALERTS)) return;
            Player player = context.player;
            Refactor actor = new Refactor("<player>", raid ? "" : alert.getName());
            if (panic) {
                if (position.getExpiresAt() <= GameTime.millis()) return;
                sendPosition(player, settings, position, TL.COMMAND_PANIC_MESSAGE, actor);
            } else if (raid) {
                TL.COMMAND_ALERT_RAID_MESSAGE.send(player);
            } else {
                TL.COMMAND_ALERT_MESSAGE.send(player, actor, new Refactor("<message>", alert.getMessage()));
            }
            if (settings.isTitles() && !context.fPlayer.getSetting(FactionSettings.MUTE_TITLES)) {
                TL title = panic ? TL.COMMAND_PANIC_TITLE : raid ? TL.COMMAND_ALERT_RAID_TITLE : TL.COMMAND_ALERT_TITLE;
                player.sendTitle(AdvancedMessage.legacyString(title.getDefault(), actor), raid ? "" : alert.getName());
            }
            String sound = panic ? settings.getPanicSound() : settings.getAlertSound();
            if (!sound.isEmpty() && !context.fPlayer.getSetting(FactionSettings.MUTE_SOUNDS)) {
                player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
            }
        });
    }

    public static void location(MemoryFaction faction, CoordinationSettings settings, Permission action,
                                String name, Waypoint point) {
        GatewayEvent event = action == Permission.PING ? GatewayEvent.PING
                : point == null ? GatewayEvent.RALLY_CLEARED : GatewayEvent.RALLY_SET;
        GatewayBridge.publish(faction, event, name, coordinates(point));
        deliver(faction, settings, context -> {
            if (!canNavigate(context) || context.fPlayer.getSetting(FactionSettings.MUTE_LOCATIONS)) return;
            long now = GameTime.millis();
            Coordination state = faction.getCoordination();
            boolean ping = action == Permission.PING;
            if ((ping ? state.ping(now) : state.rally(now)) != point) return;
            Refactor actor = new Refactor("<player>", name);
            if (point == null) {
                TL.COMMAND_RALLY_CLEARED.send(context.player, actor);
            } else {
                sendPosition(context.player, settings, point, ping ? TL.COMMAND_PING_MESSAGE : TL.COMMAND_RALLY_MESSAGE,
                        actor, new Refactor("<time>", Times.getDurationBreakdown(point.getExpiresAt() - now)));
            }
        });
    }

    private static String coordinates(Waypoint point) {
        if (point == null || !AtlasConfig.getInstance().getPlugin().isGatewayCoordinates()) return "";
        return point.getWorld() + " " + point.getX() + " " + point.getY() + " " + point.getZ();
    }

    public static boolean canNavigate(CommandContext context) {
        return allowed(context, FactionsPlugin.getInstance().getBaseCommand().cmdRally);
    }

    private static boolean allowed(CommandContext context, FCommand command) {
        return command.requirements.computeRequirements(context, false)
                && CommandRestrictions.forPlayer(context.player, context.fPlayer)
                .allows(context.alias, command.getAliases().get(0));
    }

    public static void showRally(Player player, Waypoint point, long now, CoordinationSettings settings) {
        if (point == null) {
            TL.COMMAND_RALLY_EMPTY.send(player);
            return;
        }
        sendPosition(player, settings, point, TL.COMMAND_RALLY_VIEW,
                new Refactor("<direction>", point.direction(player.getLocation())),
                new Refactor("<time>", Times.getDurationBreakdown(point.getExpiresAt() - now)));
    }

    private static void sendPosition(Player player, CoordinationSettings settings, Waypoint point, TL template,
                                     Refactor... values) {
        String text = AdvancedMessage.legacyString(template.getDefault(), values).replace("<position>", point.position());
        if (settings.isClickableCoordinates()) {
            new AtlasMessage(text).suggest(point.getX() + " " + point.getY() + " " + point.getZ()).send(player);
        } else {
            player.sendMessage(text);
        }
    }

    private static void deliver(MemoryFaction faction, CoordinationSettings settings, Consumer<CommandContext> send) {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        for (FPlayer member : faction.getFPlayersWhereOnline(true)) {
            Player player = member.getPlayer();
            if (player == null) continue;
            plugin.getTaskScheduler().runForEntity("faction-notice-" + member.getId(), player, () -> {
                if (plugin.isLocked() || settings != AtlasConfig.getInstance().getCoordination()
                        || !player.isOnline()) return;
                CommandContext context = new CommandContext(player, Collections.emptyList(), "f");
                if (context.faction != faction || (!settings.isIncludeAlts() && context.fPlayer.isAlt())) return;
                send.accept(context);
            });
        }
    }
}
