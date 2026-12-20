package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.competition.TopHistory.Summary;
import com.massivecraft.factions.modules.recruitment.Application;
import com.massivecraft.factions.modules.recruitment.Listing;
import com.massivecraft.factions.persist.MemoryFaction;
import org.bukkit.inventory.ItemStack;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class RecruitmentDisplay {

    private final ItemLibrary items = ItemLibrary.getInstance();
    private final DateTimeFormatter clock = DateTimeFormatter.ofPattern("MMM d HH:mm", Locale.ENGLISH)
            .withZone(AtlasConfig.getInstance().getActivity().getZone());

    static String label(String key) {
        return AtlasConfig.getInstance().getMenu().getRecruitmentLabels().getOrDefault(key, key);
    }

    private String time(long millis) {
        return clock.format(Instant.ofEpochMilli(millis));
    }

    private String value(String text) {
        return text.isEmpty() ? label("hidden") : text;
    }

    ItemStack field(String title, String value, boolean editable) {
        return items.create(editable ? ItemIcons.RECRUIT_CHOICE : ItemIcons.RECRUIT_ANSWER,
                new Refactor("<field>", title), new Refactor("<value>", value(value)));
    }

    ItemStack application(String name, Application entry) {
        return items.create(ItemIcons.RECRUIT_ENTRY, new Refactor("<name>", name),
                new Refactor("<tag>", entry.getTag()), new Refactor("<submitted>", time(entry.getSubmitted())),
                new Refactor("<deadline>", time(entry.getExpires())),
                new Refactor("<status>", label(entry.state(GameTime.millis()).name().toLowerCase(Locale.ROOT))));
    }

    ItemStack card(String name, Listing entry, MemoryFaction team) {
        return card(name, entry, team, false);
    }

    ItemStack card(String name, Listing entry, MemoryFaction team, boolean showRank) {
        String hidden = label("hidden");
        boolean stats = entry.isStatistics() && AtlasConfig.getInstance().getRecruitment().isStatistics();
        boolean visible = entry.visible(GameTime.millis());
        FactionTopSettings top = AtlasConfig.getInstance().getFactionTop();
        Summary summary = showRank && team != null && top.isEnabled() && top.isHistoryEnabled()
                ? team.getTopHistory().summary(top.getMaxGapSeconds()) : null;
        return items.create(team == null ? ItemIcons.RECRUIT_PROFILE : ItemIcons.RECRUIT_FACTION,
                new Refactor("<name>", name), new Refactor("<status>", label(entry.isBlocked()
                        ? "blocked" : visible ? "live" : "draft")),
                new Refactor("<time>", visible ? time(entry.getExpires()) : hidden),
                new Refactor("<roles>", value(String.join(", ", entry.getRoles()))),
                new Refactor("<region>", value(entry.getRegion())), new Refactor("<zone>", value(entry.getZone())),
                new Refactor("<experience>", value(entry.getExperience())),
                new Refactor("<schedule>", value(entry.getSchedule())), new Refactor("<about>", entry.getAbout()),
                new Refactor("<kills>", stats ? String.valueOf(entry.getKills()) : hidden),
                new Refactor("<deaths>", stats ? String.valueOf(entry.getDeaths()) : hidden),
                new Refactor("<kd>", stats ? String.format(Locale.ROOT, "%.2f",
                        (double) entry.getKills() / Math.max(1, entry.getDeaths())) : hidden),
                new Refactor("<members>", team == null ? hidden : String.valueOf(team.getSize())),
                new Refactor("<rank>", summary == null ? hidden : String.valueOf(summary.getLatest().getRank())),
                new Refactor("<value>", summary == null ? hidden
                        : NumberFormat.getIntegerInstance(Locale.US).format(summary.getLatest().getScore())));
    }
}
