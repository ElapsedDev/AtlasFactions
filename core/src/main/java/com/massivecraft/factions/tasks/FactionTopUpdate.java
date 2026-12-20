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
import com.massivecraft.factions.modules.progression.Progression;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.logging.Level;

public class FactionTopUpdate {

    private static final FactionTopUpdate INSTANCE = new FactionTopUpdate();

    private final Queue<Faction> factionQueue = new ArrayDeque<>();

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

        factionQueue.clear();
        factionQueue.addAll(Factions.getInstance().getAllFactions());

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

        Faction faction;

        while ((faction = factionQueue.poll()) != null) {
            if (faction.isSystemFaction()) continue;

            try {
                new FactionValueCheck(faction);
            } catch (RuntimeException | Error failure) {
                factionQueue.clear();
                lead.reset();
                updating = false;
                Cache.getInstance().setFactionTopUpdating(false);
                throw failure;
            }

            return;
        }

        finish();
    }

    private void finish() {
        factionQueue.clear();
        updating = false;

        Cache.getInstance().setFactionTopUpdating(false);
        TL.print(Level.INFO, "Ending Faction Update Event, It took " + (System.currentTimeMillis() - startedTime) + "ms");

        TaskScheduler scheduler = scheduler();
        boolean reloaded = startingSettings != AtlasConfig.getInstance().getFactionTop();
        startingSettings = null;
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
        factionQueue.clear();
        lead.reset();
        startedTime = 0L;
        startingSettings = null;
        updating = false;
        Cache.getInstance().setFactionTopUpdating(false);
    }

    static int getQueuedFactionCount() {
        return INSTANCE.factionQueue.size();
    }

    private static TaskScheduler scheduler() {
        return FactionsPlugin.getInstance().getTaskScheduler();
    }

}
