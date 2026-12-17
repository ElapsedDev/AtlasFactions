package com.massivecraft.factions.structure;

import com.massivecraft.factions.GameTime;
import lombok.Getter;
import org.bukkit.entity.EntityType;

@Getter
public class FactionSpawnerValue {

    private long placed;
    private EntityType entityType;
    private int amount;
    private boolean max;

    public FactionSpawnerValue(EntityType type, int amount) {
        this.placed = GameTime.millis();
        this.entityType = type;
        this.amount = amount;
        this.max = false;
    }

    private FactionSpawnerValue(long placed, EntityType entityType, int amount, boolean max) {
        this.placed = placed;
        this.entityType = entityType;
        this.amount = amount;
        this.max = max;
    }

    public synchronized void setAmount(int amount) {
        this.amount = amount;
    }

    public synchronized void setMax(boolean max) {
        this.max = max;
    }

    public synchronized void addSpawnerAmount(int amount) {
        this.amount += amount;
    }

    public synchronized FactionSpawnerValue copy() {
        return new FactionSpawnerValue(placed, entityType, amount, max);
    }

}
