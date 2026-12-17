package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.structure.RaidTimer;
import com.massivecraft.factions.util.Times;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

public class RaidTimerReminder implements Runnable {

    @Override
    public void run() {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        TaskScheduler scheduler = plugin.getTaskScheduler();
        RaidSettings settings = AtlasConfig.getInstance().getRaid();
        List<String> reminder = settings.getInfoMessages();
        long currentTime = GameTime.millis();

        for (Faction faction : Factions.getInstance().getAllFactions()) {

            if (faction.isSystemFaction()) continue;

            Faction defender = faction.getRaiding();
            Optional<RaidTimer> timer = RaidTimer.forPair(settings, faction, defender, currentTime);
            if (!timer.isPresent()) continue;

            String phase = timer.get().getPhase().getName();
            String victim = defender.getTag();
            String time = Times.getDurationBreakdown(timer.get().getRemainingMillis());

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
