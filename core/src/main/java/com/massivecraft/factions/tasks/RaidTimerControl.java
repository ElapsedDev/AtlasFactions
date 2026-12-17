package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.RaidTimer;

import java.util.Optional;

public class RaidTimerControl implements Runnable {

    @Override
    public void run() {
        RaidSettings settings = AtlasConfig.getInstance().getRaid();
        long now = GameTime.millis();

        Factions factions = Factions.getInstance();
        for (Faction defender : factions.getAllFactions()) {
            if (defender == null || defender.isSystemFaction()) continue;
            Faction attacker;
            synchronized (factions) {
                if (defender.isCurrentlyRaiding()) {
                    Faction target = defender.getRaiding();
                    if (target == null || !target.isRaidTimerActive() || !defender.getId().equals(target.getRaiderID())) {
                        defender.setCurrentlyRaiding(false);
                    }
                }
                if (!defender.isRaidTimerActive()) continue;

                attacker = defender.getRaider();
                if (attacker == null || attacker.isSystemFaction()) {
                    defender.endRaidTimer();
                    continue;
                }

                Optional<RaidTimer> timer = RaidTimer.at(settings, defender.getRaidTimer(), now);
                if (timer.isPresent()) {
                    defender.setPhase(timer.get().getPhaseKey());
                    continue;
                }
                defender.endRaidTimer();
            }

            Refactor victim = new Refactor("<victim>", defender.getTag());
            TL.message(defender, settings.getEndMessages(), victim);
            TL.message(attacker, settings.getEndMessages(), victim);
        }
    }
}
