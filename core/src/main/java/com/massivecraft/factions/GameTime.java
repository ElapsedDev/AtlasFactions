package com.massivecraft.factions;

import java.time.Clock;

/** Wall time for gameplay deadlines. Scheduler ticks and elapsed work budgets are independent. */
public final class GameTime {

    static volatile Clock clock = Clock.systemUTC();

    private GameTime() {
    }

    public static long millis() {
        return clock.millis();
    }
}
