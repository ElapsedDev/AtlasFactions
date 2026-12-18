package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CoordinationSettings;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemKey;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.menus.SettingsMenu.FactionSettings;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.coordination.Alert;
import com.massivecraft.factions.modules.coordination.Waypoint;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.RaidTimer;
import com.massivecraft.factions.util.Times;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class CoordinationDisplay {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss VV");

    private final AtlasConfig config = AtlasConfig.getInstance();
    private final ItemLibrary items = ItemLibrary.getInstance();
    private final long now = GameTime.millis();
    private final MemoryFaction faction;
    private final CommandContext context;

    CoordinationDisplay(CommandContext context) {
        this.context = context;
        this.faction = (MemoryFaction) context.faction;
    }

    String command(String id, CheckDisplay checks) {
        switch (id) {
            case "settings": return "alerts settings";
            case "rally-set": return "rally set";
            case "rally-clear": return "rally clear";
            case "shield":
            case "raid":
            case "rally":
            case "alerts":
            case "ping": return id;
            default: return checks.command(id);
        }
    }

    ItemStack button(MenuEntry.Item item, CheckDisplay checks) {
        switch (item.getId()) {
            case "shield":
                return items.create(item, new Refactor("<state>", label(faction.isShieldActive() ? "active" : "inactive")));
            case "raid":
                return items.create(item, new Refactor("<defending>", raid(faction.getRaider(), faction)),
                        new Refactor("<attacking>", raid(faction, faction.getRaiding())));
            case "rally":
                Waypoint rally = faction.getCoordination().rally(now);
                return items.create(item, new Refactor("<position>", rally == null ? label("no-rally") : rally.position()),
                        new Refactor("<direction>", rally == null ? "" : rally.direction(context.player.getLocation())),
                        new Refactor("<remaining>", rally == null ? "" : Times.getDurationBreakdown(rally.getExpiresAt() - now)));
            case "alerts":
                List<Alert> recent = faction.getCoordination().history(1);
                if (!recent.isEmpty()) return alert(item, recent.get(0));
                return items.create(item, new Refactor("<latest>", label("no-alerts")), new Refactor("<message>", ""));
            default:
                return checks.button(item);
        }
    }

    private String raid(Faction attacker, Faction defender) {
        Optional<RaidTimer> timer = RaidTimer.forPair(config.getRaid(), attacker, defender, now);
        if (!timer.isPresent()) return label("inactive");
        Faction opponent = attacker == faction ? defender : attacker;
        return label("raid-timer").replace("<faction>", opponent.getTag())
                .replace("<remaining>", Times.getDurationBreakdown(timer.get().getRemainingMillis()));
    }

    List<Alert> history() {
        return faction.getCoordination().history(config.getCoordination().getHistoryLimit());
    }

    ItemStack entry(Alert alert) {
        return alert(ItemIcons.ALERT_ENTRY, alert);
    }

    private ItemStack alert(ItemKey item, Alert alert) {
        String key = alert.getKind().name().toLowerCase(Locale.ROOT);
        String type = label(key);
        String actor = alert.getKind() == Alert.Kind.RAID ? label("raid-source") : alert.getName();
        String message = alert.getKind() == Alert.Kind.ALERT ? alert.getMessage() : label(key + "-message");
        String elapsed = label("ago").replace("<elapsed>", Times.getDurationBreakdown(now - alert.getTimestamp()));
        String timestamp = TIMESTAMP.format(Instant.ofEpochMilli(alert.getTimestamp()).atZone(config.getActivity().getZone()));
        return items.create(item, new Refactor("<latest>", label("latest")), new Refactor("<player>", actor),
                new Refactor("<type>", type), new Refactor("<elapsed>", elapsed),
                new Refactor("<timestamp>", timestamp), new Refactor("<message>", message));
    }

    FactionSettings preference(String id) {
        CoordinationSettings settings = config.getCoordination();
        switch (id) {
            case "alerts": return FactionSettings.MUTE_ALERTS;
            case "panic": return FactionSettings.MUTE_PANIC;
            case "locations": return FactionSettings.MUTE_LOCATIONS;
            case "titles": return settings.isTitles() ? FactionSettings.MUTE_TITLES : null;
            case "sounds": return settings.getAlertSound().isEmpty() && settings.getPanicSound().isEmpty()
                    ? null : FactionSettings.MUTE_SOUNDS;
            case "navigation": return settings.isActionBar() ? FactionSettings.HIDE_NAVIGATION : null;
            case "compass": return settings.isCompass() ? FactionSettings.TRACK_COMPASS : null;
            default: return null;
        }
    }

    ItemStack preferenceButton(MenuEntry.Item item, FactionSettings setting) {
        boolean selected = context.fPlayer.getSetting(setting);
        boolean enabled = setting == FactionSettings.TRACK_COMPASS ? selected : !selected;
        return items.create(item, new Refactor("<status>", label(enabled ? "enabled" : "muted")));
    }

    private String label(String key) {
        return config.getMenu().getStatsLabels().getOrDefault(key, key);
    }
}
