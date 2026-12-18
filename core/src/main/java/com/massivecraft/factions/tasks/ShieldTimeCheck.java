package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;

public class ShieldTimeCheck implements Runnable {

    @Override
    public void run() {

        for (Faction faction : Factions.getInstance().getAllFactions()) {

            if (faction.isSystemFaction()) continue;

            faction.refreshShield();
            CheckReminders.tick(faction);
        }
    }
}
