package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.commands.misc.FactionRanking;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.databases.Cache;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.modules.competition.Standings;
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.logging.Level;

public class FactionTopUpdate {

    private static final FactionTopUpdate INSTANCE = new FactionTopUpdate();

    private List<Faction> roster = Collections.emptyList();
    private int nextFaction;

    private final Standings standings = new Standings();
    private final Lead lead = new Lead();
    private long startedTime;
    private boolean updating;
    private boolean incomplete;
    private FactionTopSettings startingSettings;

    private FactionTopUpdate() {}

    public static void start() {
        scheduler().runGlobal("faction-top-start", INSTANCE::begin);
    }

    private synchronized void begin() {
        if (updating || !AtlasConfig.getInstance().getFactionTop().isEnabled()) return;

        roster = Factions.getInstance().getAllFactions();
        nextFaction = 0;

        startedTime = System.currentTimeMillis();
        startingSettings = AtlasConfig.getInstance().getFactionTop();
        incomplete = false;
        updating = true;

        Cache.getInstance().setFactionTopUpdating(true);
        TL.print(Level.INFO, "Starting Faction Update Event");

        advance();
    }

    public static void next() {
        next(true);
    }

    static void next(boolean complete) {
        scheduler().runGlobal("faction-top-next", () -> {
            if (!complete) INSTANCE.incomplete = true;
            INSTANCE.advance();
        });
    }

    private synchronized void advance() {
        if (!updating) return;
        if (!AtlasConfig.getInstance().getFactionTop().isEnabled()) {
            clear();
            return;
        }

        while (nextFaction < roster.size()) {
            Faction faction = roster.get(nextFaction++);
            if (faction.isSystemFaction()) continue;

            try {
                new FactionValueCheck(faction);
            } catch (RuntimeException | Error failure) {
                clear();
                throw failure;
            }

            return;
        }

        finish();
    }

    private void finish() {
        List<Faction> scannedFactions = roster;
        roster = Collections.emptyList();
        nextFaction = 0;
        updating = false;

        Cache.getInstance().setFactionTopUpdating(false);
        TL.print(Level.INFO, "Ending Faction Update Event, It took " + (System.currentTimeMillis() - startedTime) + "ms");

        TaskScheduler scheduler = scheduler();
        FactionTopSettings scanned = startingSettings;
        boolean reloaded = scanned != AtlasConfig.getInstance().getFactionTop();
        startingSettings = null;
        if (!incomplete && !reloaded && !FactionsPlugin.getInstance().isLocked()) {
            standings.record(scanned, GameTime.millis(), scannedFactions);
        } else {
            standings.reset();
        }
        recordLeader(!incomplete && !reloaded);
        TL result = incomplete || reloaded ? TL.COMMAND_FTOP_PARTIAL : TL.COMMAND_FTOP_UPDATE;

        for (Player player : Bukkit.getOnlinePlayers()) {
            scheduler.runForEntity(
                    "faction-top-finished-" + player.getUniqueId(),
                    player,
                    () -> result.send(player)
            );
        }
    }

    private void recordLeader(boolean complete) {
        ProgressionSettings rules = AtlasConfig.getInstance().getFaction().getProgression();
        if (!complete || FactionsPlugin.getInstance().isLocked() || rules == null
                || rules.getRewards().getAchievements().values().stream()
                .noneMatch(rule -> "top-minutes".equals(rule.getSource()))) {
            lead.reset();
            return;
        }
        lead.observe(FactionRanking.verifiedLeader(), rules, GameTime.millis());
    }

    // Only count time bracketed by consecutive successful scans in this server session.
    static final class Lead {
        private Faction leader;
        private long leadingSince;
        private long lastScan;
        private ProgressionSettings previousRules;

        void reset() {
            leader = null;
            previousRules = null;
        }

        void observe(Faction current, ProgressionSettings rules, long now) {
            if (current != leader || previousRules != rules || now < lastScan
                    || now - lastScan > rules.getRewards().getTopMaxGap()) leadingSince = now;
            previousRules = rules;
            leader = current;
            lastScan = now;
            if (current != null && now - leadingSince >= 60000) {
                Progression.top(current, rules, (int) ((now - leadingSince) / 60000), now);
            }
        }
    }

    public static void clearAll() {
        INSTANCE.clear();
    }

    private synchronized void clear() {
        roster = Collections.emptyList();
        nextFaction = 0;
        standings.reset();
        lead.reset();
        startedTime = 0L;
        startingSettings = null;
        updating = false;
        Cache.getInstance().setFactionTopUpdating(false);
    }

    static int getQueuedFactionCount() {
        return INSTANCE.roster.size() - INSTANCE.nextFaction;
    }

    private static TaskScheduler scheduler() {
        return FactionsPlugin.getInstance().getTaskScheduler();
    }

}
