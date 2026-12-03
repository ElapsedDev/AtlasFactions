package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Board;

public class RaidClaimControlTask implements Runnable {

    @Override
    public void run() {

        Board board = Board.getInstance();
        int removed = board.removeExpiredRaidClaims(System.currentTimeMillis());

        if (removed > 0) board.save(false);
    }
}
