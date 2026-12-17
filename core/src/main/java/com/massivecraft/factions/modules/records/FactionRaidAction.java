package com.massivecraft.factions.modules.records;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.Times;
import org.bukkit.inventory.ItemStack;

public class FactionRaidAction implements FactionActionRecord {

    // The legacy amount field holds a nonnegative opening valuation. Preserve its numeric shape.
    public static final transient double UNAVAILABLE = -1.0D;

    private final String raider, raidee;
    private final double amount;
    private final long date;

    public FactionRaidAction(Faction raider, Faction raidee, double amount) {
        this.raider = raider.getTag();
        this.raidee = raidee.getTag();
        this.amount = amount;
        this.date = System.currentTimeMillis();
    }

    public double getOpeningValue() {
        return amount;
    }

    @Override
    public ItemStack getItemLog() {
        String value = amount == UNAVAILABLE ? "Unavailable" : Double.toString(amount);
        return FactionAction.RAID.createLog(
                        new Refactor("<raider>", raider),
                        new Refactor("<raidee>", raidee),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date)),
                        new Refactor("<amount>", value),
                        new Refactor("<opening-value>", amount == UNAVAILABLE ? value : "$" + value)
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.RAID;
    }

}
