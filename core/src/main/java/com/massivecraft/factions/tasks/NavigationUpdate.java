package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CoordinationSettings;
import com.massivecraft.factions.menu.menus.SettingsMenu.FactionSettings;
import com.massivecraft.factions.message.AdvancedMessage;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.coordination.Coordination;
import com.massivecraft.factions.modules.coordination.FactionNotices;
import com.massivecraft.factions.modules.coordination.Waypoint;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.util.Times;
import lombok.Value;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

final class NavigationUpdate {

    private final Map<UUID, Compass> compasses = new ConcurrentHashMap<>();

    void update(Player player, Location current) {
        AtlasConfig config = AtlasConfig.getInstance();
        CoordinationSettings settings = config.getCoordination();
        if (!settings.available(Permission.RALLY) || (!settings.isCompass() && !settings.isActionBar())
                || FactionsPlugin.getInstance().isLocked() || !player.isOnline()) {
            restore(player);
            return;
        }
        FPlayer member = FPlayers.getInstance().getByPlayer(player);
        Faction faction = member.getFaction();
        if (!(faction instanceof MemoryFaction) || !faction.isNormal() || (member.isAlt() && !settings.isIncludeAlts())) {
            restore(player);
            return;
        }
        Coordination state = ((MemoryFaction) faction).getCoordination();
        long now = GameTime.millis();
        Waypoint ping = settings.available(Permission.PING) ? state.ping(now) : null;
        Waypoint target = ping == null ? state.rally(now) : ping;
        if (target == null) {
            restore(player);
            return;
        }
        CommandContext context = new CommandContext(player, Collections.emptyList(), "f");
        if (context.faction != faction || !FactionNotices.canNavigate(context)) {
            restore(player);
            return;
        }
        if (settings.isActionBar() && !member.getSetting(FactionSettings.HIDE_NAVIGATION)) {
            String kind = ping == null ? "rally" : "ping";
            AdvancedMessage.actionBar(player, TL.COMMAND_RALLY_NAVIGATION.getDefault(),
                    new Refactor("<kind>", config.getMenu().getStatsLabels().getOrDefault(kind, kind)),
                    new Refactor("<direction>", target.direction(current)),
                    new Refactor("<time>", Times.getDurationBreakdown(target.getExpiresAt() - now)));
        }
        if (settings.isCompass() && member.getSetting(FactionSettings.TRACK_COMPASS) && target.sameWorld(current)) {
            track(player, target);
        } else {
            restore(player);
        }
    }

    private void track(Player player, Waypoint target) {
        UUID id = player.getUniqueId();
        Compass active = compasses.get(id);
        if (active != null && active.target == target) return;
        Location previous = player.getCompassTarget();
        if (active != null && active.matches(previous)) previous = active.previous;
        if (previous == null) return;
        compasses.put(id, new Compass(previous.clone(), target));
        player.setCompassTarget(new Location(player.getWorld(), target.getX(), target.getY(), target.getZ()));
    }

    void restore(Player player) {
        Compass active = compasses.remove(player.getUniqueId());
        // Another plugin may have assigned its own destination during the rally.
        if (active != null && active.matches(player.getCompassTarget())) player.setCompassTarget(active.previous);
    }

    void forget(UUID id) {
        compasses.remove(id);
    }

    boolean tracking(Player player) {
        return compasses.containsKey(player.getUniqueId());
    }

    @Value
    private static class Compass {
        Location previous;
        Waypoint target;

        boolean matches(Location location) {
            return location != null && target.sameWorld(location) && location.getBlockX() == target.getX()
                    && location.getBlockY() == target.getY() && location.getBlockZ() == target.getZ();
        }
    }
}
