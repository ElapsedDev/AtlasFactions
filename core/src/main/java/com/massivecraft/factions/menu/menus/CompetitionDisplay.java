package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.competition.RaidReports.Participant;
import com.massivecraft.factions.modules.competition.RaidReports.Report;
import com.massivecraft.factions.modules.competition.TopHistory.Sample;
import com.massivecraft.factions.modules.competition.TopHistory.Summary;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.util.Times;
import org.bukkit.inventory.ItemStack;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class CompetitionDisplay {

    private final ItemLibrary items = ItemLibrary.getInstance();
    private final Map<String, String> labels = AtlasConfig.getInstance().getMenu().getStatsLabels();
    private final DateTimeFormatter clock = DateTimeFormatter.ofPattern("MMM d HH:mm:ss", Locale.ENGLISH)
            .withZone(AtlasConfig.getInstance().getActivity().getZone());
    private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.US);

    String label(String key) {
        return labels.getOrDefault(key, key);
    }

    private String date(long time) {
        return time == 0 ? label("no-data") : clock.format(Instant.ofEpochMilli(time));
    }

    private String signed(Number amount) {
        if (amount == null) return label("no-data");
        return (amount.longValue() > 0 ? "+" : "") + numbers.format(amount);
    }

    private String value(long amount) {
        return amount < 0 ? label("no-data") : numbers.format(amount);
    }

    ItemStack report(Report report) {
        long end = report.getEnded() == 0 ? GameTime.millis() : report.getEnded();
        boolean measured = report.getClosing() >= 0 && report.getOpening() >= 0;
        return items.create(ItemIcons.RAID_REPORT,
                new Refactor("<attacker>", report.getAttacker()), new Refactor("<defender>", report.getDefender()),
                new Refactor("<result>", label("raid-" + report.getResult())),
                new Refactor("<duration>", Times.getDurationBreakdown(end - report.getStarted())),
                new Refactor("<started>", date(report.getStarted())), new Refactor("<ended>", date(report.getEnded())),
                new Refactor("<last-hit>", date(report.getLastHit())), new Refactor("<last-kill>", date(report.getLastKill())),
                new Refactor("<breach>", date(report.getBreach())), new Refactor("<hits>", report.getHits()),
                new Refactor("<attack-kills>", report.getAttackerKills()),
                new Refactor("<defense-kills>", report.getDefenderKills()),
                new Refactor("<count>", report.getParticipants().size() + (report.isTruncated() ? "+" : "")),
                new Refactor("<opening>", value(report.getOpening())), new Refactor("<closing>", value(report.getClosing())),
                new Refactor("<change>", measured ? signed(report.getClosing() - report.getOpening()) : label("no-data")));
    }

    List<ItemStack> timeline(Report report) {
        Map<String, Long> times = new LinkedHashMap<>();
        times.put("raid-start", report.getStarted());
        times.put("raid-hit", report.getLastHit());
        times.put("raid-kill", report.getLastKill());
        times.put("raid-breach", report.getBreach());
        times.put("raid-end", report.getEnded());
        List<ItemStack> entries = new ArrayList<>();
        times.entrySet().stream().filter(entry -> entry.getValue() > 0).sorted(Map.Entry.comparingByValue())
                .forEachOrdered(entry -> entries.add(items.create(ItemIcons.RAID_MILESTONE,
                        new Refactor("<event>", label(entry.getKey())), new Refactor("<time>", date(entry.getValue())),
                        new Refactor("<elapsed>", Times.getDurationBreakdown(entry.getValue() - report.getStarted())))));
        return entries;
    }

    ItemStack participant(String name, Participant member) {
        return items.create(ItemIcons.RAID_PARTICIPANT, new Refactor("<player>", name),
                new Refactor("<hits>", member.getHits()), new Refactor("<kills>", member.getKills()),
                new Refactor("<deaths>", member.getDeaths()));
    }

    ItemStack statistics(Faction faction, List<Report> reports) {
        int attacks = 0;
        int breaches = 0;
        int lost = 0;
        long kills = 0;
        long deaths = 0;
        for (Report report : reports) {
            boolean attacking = report.attacking(faction);
            if (attacking) attacks++;
            if (report.getBreach() > 0) {
                if (attacking) breaches++;
                else lost++;
            }
            kills += attacking ? report.getAttackerKills() : report.getDefenderKills();
            deaths += attacking ? report.getDefenderKills() : report.getAttackerKills();
        }
        return items.create(ItemIcons.RAID_STATS, new Refactor("<count>", reports.size()),
                new Refactor("<attacks>", attacks), new Refactor("<defenses>", reports.size() - attacks),
                new Refactor("<for>", breaches), new Refactor("<against>", lost),
                new Refactor("<kills>", kills), new Refactor("<deaths>", deaths));
    }

    ItemStack standing(Faction faction, Summary summary, String category, int position) {
        Sample latest = summary.getLatest();
        FactionValue current = ValueData.get(faction.getId());
        boolean verified = current != null && current.isVerified() && current.getLastCheckTimeStamp() <= latest.getTime()
                && current.getLastCheckValue() == latest.getScore();
        String lead = Times.getDurationBreakdown(summary.getLeadMillis());
        Long metric = summary.metric(category);
        String formatted = "lead".equals(category) ? lead : "hour".equals(category) || "day".equals(category)
                ? signed(metric) : value(metric);
        return items.create(ItemIcons.TOP_ROW, new Refactor("<position>", position),
                new Refactor("<metric>", formatted), new Refactor("<category>", label("top-" + category)),
                new Refactor("<status>", label(verified ? "top-current" : "top-prior")),
                new Refactor("<rank>", latest.getRank()), new Refactor("<time>", date(latest.getTime())),
                new Refactor("<faction>", faction.getTag()), new Refactor("<value>", value(latest.getScore())),
                new Refactor("<movement>", signed(summary.getMovement())), new Refactor("<hour>", signed(summary.getHour())),
                new Refactor("<day>", signed(summary.getDay())), new Refactor("<peak>", value(summary.getPeak())),
                new Refactor("<lead>", lead));
    }

    ItemStack sample(String tag, Sample point) {
        return items.create(ItemIcons.TOP_SAMPLE, new Refactor("<faction>", tag),
                new Refactor("<time>", date(point.getTime())), new Refactor("<value>", value(point.getScore())),
                new Refactor("<rank>", point.getRank()));
    }

    ItemStack payout(MenuEntry.Item button, long deadline) {
        long remaining = deadline - GameTime.millis();
        return items.create(button, new Refactor("<time>", date(deadline)),
                new Refactor("<remaining>", remaining > 0 ? Times.getDurationBreakdown(remaining) : label("top-due")));
    }
}
