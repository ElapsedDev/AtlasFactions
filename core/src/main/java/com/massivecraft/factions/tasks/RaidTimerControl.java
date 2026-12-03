package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.structure.FactionPhase;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class RaidTimerControl implements Runnable {

    @Override
    public void run() {

        RaidSettings settings = AtlasConfig.getInstance().getRaid();
        Map<Integer, FactionPhase> phases = settings.getPhases();
        List<String> endMessages = settings.getEndMessages();
        int defaultPhase = settings.getDefaultPhase();

        for (Faction faction : Factions.getInstance().getAllFactions()) {

            if (faction == null) continue;

            if (faction.getRaider() == null) {
                faction.endRaidTimer();
                continue;
            }

            if (!faction.isRaidTimerActive() || faction.getRaidTimer() == 0) continue;

            int minutes = (int) TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - faction.getRaidTimer());

            if (minutes >= defaultPhase) {
                TL.message(faction, endMessages, new Refactor("<victim>", faction.getTag()));
                TL.message(faction.getRaider(), endMessages, new Refactor("<victim>", faction.getTag()));

                faction.endRaidTimer();
                continue;
            }

            int timeLeft = (int) TimeUnit.MILLISECONDS.toMinutes(((long) (defaultPhase + 1) * 60 * 1000) - (System.currentTimeMillis() - faction.getRaidTimer()));
            int phaseCache = 0;

            for (Integer integer : phases.keySet()) {
                if (timeLeft >= integer) {
                    phaseCache = integer;
                }
            }

            faction.setPhase(phaseCache);
        }
    }
}
