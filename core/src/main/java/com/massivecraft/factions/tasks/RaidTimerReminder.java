package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.util.Times;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class RaidTimerReminder implements Runnable {

    @Override
    public void run() {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        TaskScheduler scheduler = plugin.getTaskScheduler();
        int defaultPhase = AtlasConfig.getInstance().getRaid().getDefaultPhase();
        List<String> reminder = new ArrayList<>(
                AtlasConfig.getInstance().getRaid().getInfoMessages()
        );
        long currentTime = System.currentTimeMillis();

        for (Faction faction : Factions.getInstance().getAllFactions()) {

            if (faction.isSystemFaction()) continue;

            if (!faction.isCurrentlyRaiding()) continue;

            String phase = faction.getRaiding().getPhase().getName();
            String victim = faction.getRaiding().getTag();
            String time = Times.getDurationBreakdown(
                    (defaultPhase * 60_000L)
                            - (currentTime - faction.getRaiding().getRaidTimer())
            );

            for (FPlayer fPlayer : faction.getFPlayersWhereOnline(true)) {
                Player player = fPlayer.getPlayer();
                if (player == null) continue;

                scheduler.runForEntity(
                        "raid-timer-reminder-" + player.getUniqueId(),
                        player,
                        () -> TL.message(fPlayer, reminder,
                                new Refactor("<phase>", phase),
                                new Refactor("<victim>", victim),
                                new Refactor("<time>", time))
                );
            }
        }
    }
}
