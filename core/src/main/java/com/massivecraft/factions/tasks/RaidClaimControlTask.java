package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.GameTime;

public class RaidClaimControlTask implements Runnable {

    @Override
    public void run() {

        Board board = Board.getInstance();
        int removed = board.removeExpiredRaidClaims(GameTime.millis());

        if (removed > 0) board.save(false);
    }
}
