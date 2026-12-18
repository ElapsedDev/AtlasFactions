package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.CheckSettings;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.checks.CheckType;
import com.massivecraft.factions.modules.checks.DefenseChecks;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.util.Times;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class CheckDisplay {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss VV");

    private final long now = GameTime.millis();
    private final AtlasConfig config = AtlasConfig.getInstance();
    private final MenuSettings layout = config.getMenu();
    private final ItemLibrary items = ItemLibrary.getInstance();
    private final Map<String, FPlayer> members = new HashMap<>();
    private final MemoryFaction faction;
    private final DefenseChecks checks;

    CheckDisplay(MemoryFaction faction, List<FPlayer> visible) {
        this.faction = faction;
        this.checks = faction.getDefenseChecks();
        for (FPlayer player : visible) members.put(player.getId(), player);
    }

    String command(String button) {
        switch (button) {
            case "walls": return "check walls";
            case "buffers": return "check buffers";
            case "history": return "checks";
            case "rankings": return "checks top";
            case "back": return "menu";
            default: return null;
        }
    }

    ItemStack button(MenuEntry.Item item) {
        CheckType type;
        switch (item.getId()) {
            case "walls": type = CheckType.WALLS; break;
            case "buffers": type = CheckType.BUFFERS; break;
            default: return items.create(item);
        }
        CheckSettings settings = config.getChecks();
        CheckSettings.Rules rules = type.rules(settings);
        boolean paused = type.paused(faction, settings, config.getFaction().isGrace());
        DefenseChecks.Status status = checks.status(type, rules, paused, now);
        DefenseChecks.Entry last = status.getLast();
        String state;
        if (status.isPaused()) state = "paused";
        else if (status.getRemaining() == 0) state = "overdue";
        else if (status.getRemaining() <= rules.getReminder()) state = "soon";
        else state = "pending";
        return items.create(item, new Refactor("<state>", label(state)),
                new Refactor("<player>", last == null ? label("never") : name(last)),
                new Refactor("<elapsed>", last == null ? "" : elapsed(last)),
                new Refactor("<remaining>", Times.getDurationBreakdown(status.getRemaining())));
    }

    List<DefenseChecks.Entry> history(String memberId) {
        List<DefenseChecks.Entry> entries = checks.history();
        int limit = config.getChecks().getHistoryLimit();
        if (entries.size() > limit) entries.subList(limit, entries.size()).clear();
        entries.removeIf(entry -> !members.containsKey(entry.getMemberId())
                || (memberId != null && !entry.getMemberId().equals(memberId)));
        return entries;
    }

    ItemStack entry(DefenseChecks.Entry entry) {
        String time = TIMESTAMP.format(Instant.ofEpochMilli(entry.getTime()).atZone(config.getActivity().getZone()));
        return items.create(ItemIcons.CHECK_HISTORY_ENTRY, new Refactor("<player>", name(entry)),
                new Refactor("<type>", layout.checkLabel(entry.getType())),
                new Refactor("<timestamp>", time), new Refactor("<elapsed>", elapsed(entry)));
    }

    private String name(DefenseChecks.Entry entry) {
        FPlayer player = members.get(entry.getMemberId());
        return player != null && player.getFaction() == faction ? player.getName() : label("unavailable");
    }

    private String elapsed(DefenseChecks.Entry entry) {
        return label("ago").replace("<elapsed>", Times.getDurationBreakdown(now - entry.getTime()));
    }

    private String label(String key) {
        return layout.getStatsLabels().getOrDefault(key, key);
    }
}
