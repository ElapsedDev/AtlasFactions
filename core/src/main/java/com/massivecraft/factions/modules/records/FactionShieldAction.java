package com.massivecraft.factions.modules.records;

import com.massivecraft.factions.util.Times;
import com.massivecraft.factions.message.Refactor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.ItemStack;

public class FactionShieldAction implements FactionActionRecord {

    private long date;
    private String UUID;
    private int start, end;

    public FactionShieldAction(OfflinePlayer player, int start, int end) {
        this.date = System.currentTimeMillis();
        this.UUID = player.getUniqueId().toString();
        this.start = start;
        this.end = end;
    }

    @Override
    public ItemStack getItemLog() {
        FactionAction type = FactionAction.SHIELD;
        String name = this.UUID.equalsIgnoreCase("0") ? "N/A" : Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID)).getName();

        return type.createLog(
                new ItemStack(Material.TNT),
                        new Refactor("<time-start>", Times.fromMilitaryHour(start).getHour12()),
                        new Refactor("<time-start-marker>", Times.fromMilitaryHour(start).getMeridiem()),
                        new Refactor("<time-end>", Times.fromMilitaryHour(end).getHour12()),
                        new Refactor("<time-end-marker>", Times.fromMilitaryHour(end).getMeridiem()),
                        new Refactor("<player>", name),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date))
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.SHIELD;
    }

}
