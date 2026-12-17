package com.massivecraft.factions.structure;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.config.settings.RaidSettings;
import lombok.Value;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/** A phase key is the inclusive upper bound in minutes remaining. */
@Value
public class RaidTimer {

    int phaseKey;
    FactionPhase phase;
    long remainingMillis;

    public static Optional<RaidTimer> at(RaidSettings settings, long startedAt, long now) {
        if (startedAt <= 0) return Optional.empty();

        long duration = TimeUnit.MINUTES.toMillis(settings.getDefaultPhase());
        long remaining = duration - Math.max(0L, now - startedAt);
        if (remaining <= 0) return Optional.empty();

        for (Map.Entry<Integer, FactionPhase> entry : settings.getPhases().entrySet()) {
            if (remaining <= TimeUnit.MINUTES.toMillis(entry.getKey())) {
                return Optional.of(new RaidTimer(entry.getKey(), entry.getValue(), remaining));
            }
        }
        return Optional.empty();
    }

    public static Optional<RaidTimer> forPair(RaidSettings settings, Faction attacker, Faction defender, long now) {
        if (attacker == null || defender == null) return Optional.empty();
        synchronized (Factions.getInstance()) {
            if (!attacker.isCurrentlyRaiding() || !defender.isRaidTimerActive()
                    || attacker.getRaiding() != defender || defender.getRaider() != attacker) return Optional.empty();
            return at(settings, defender.getRaidTimer(), now);
        }
    }
}
