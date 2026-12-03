package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.databases.Cache;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.logging.Level;

public class FactionTopUpdate {

    private static final FactionTopUpdate INSTANCE = new FactionTopUpdate();

    private final Queue<Faction> factionQueue = new ArrayDeque<>();

    private long startedTime;
    private boolean updating;

    private FactionTopUpdate() {}

    public static void start() {
        scheduler().runGlobal("faction-top-start", INSTANCE::begin);
    }

    private synchronized void begin() {
        if (updating) return;

        factionQueue.clear();
        factionQueue.addAll(Factions.getInstance().getAllFactions());

        startedTime = System.currentTimeMillis();
        updating = true;

        Cache.getInstance().setFactionTopUpdating(true);
        TL.print(Level.INFO, "Starting Faction Update Event");

        advance();
    }

    public static void next() {
        scheduler().runGlobal("faction-top-next", INSTANCE::advance);
    }

    private synchronized void advance() {
        if (!updating) return;

        Faction faction;

        while ((faction = factionQueue.poll()) != null) {
            if (faction.isSystemFaction()) continue;

            try {
                new FactionValueCheck(faction);
            } catch (RuntimeException | Error failure) {
                factionQueue.clear();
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

        for (Player player : Bukkit.getOnlinePlayers()) {
            scheduler.runForEntity(
                    "faction-top-finished-" + player.getUniqueId(),
                    player,
                    () -> TL.COMMAND_FTOP_UPDATE.send(player)
            );
        }
    }

    public static void clearAll() {
        INSTANCE.clear();
    }

    private synchronized void clear() {
        factionQueue.clear();
        startedTime = 0L;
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
