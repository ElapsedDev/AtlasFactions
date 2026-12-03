package com.massivecraft.factions.tasks;

import com.massivecraft.factions.*;
import com.massivecraft.factions.databases.*;

public class AutoSave implements Runnable {

    @Override
    public void run() {

        Factions.getInstance().save(false);
        FPlayers.getInstance().save(false);
        Board.getInstance().save(false);

        Conf.save(false);
        FactionData.getInstance().save(false);
        Records.getInstance().save(false);
        ValueData.save(false);
        MiscData.save(false);
    }

}
