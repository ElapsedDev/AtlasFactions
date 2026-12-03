package com.massivecraft.factions.modules.upgrades;

import lombok.Getter;

@Getter
public final class FactionUpgrade {

    private final double chance, multiplier;

    private final int level, expansion, cost;

    private final boolean unlocked;

    public FactionUpgrade(int level, boolean unlocked, int cost) {
        this.level = level;
        this.unlocked = unlocked;
        this.cost = cost;
        this.chance = 0.0;
        this.multiplier = 0.0;
        this.expansion = 0;
    }

    public FactionUpgrade(int level, int expansion, int cost) {
        this.level = level;
        this.expansion = expansion;
        this.cost = cost;
        this.chance = 0.0;
        this.multiplier = 0.0;
        this.unlocked = false;
    }

    public FactionUpgrade(int level, double chance, double multiplier, int cost) {
        this.chance = chance;
        this.multiplier = multiplier;
        this.level = level;
        this.cost = cost;
        this.expansion = 0;
        this.unlocked = false;
    }
}
