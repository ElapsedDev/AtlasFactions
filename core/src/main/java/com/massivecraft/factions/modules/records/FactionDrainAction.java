package com.massivecraft.factions.modules.records;

import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.*;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
public class FactionDrainAction implements FactionActionRecord {

    private final String UUID, victim;
    private final double amount;
    private final long date;

    public FactionDrainAction(Player player, OfflinePlayer victim, double amount) {
        this.UUID = player.getUniqueId().toString();
        this.victim = victim.getName();
        this.amount = amount;
        this.date = System.currentTimeMillis();
    }

    @Override
    public ItemStack getItemLog() {

        FactionAction type = FactionAction.DRAIN;
        OfflinePlayer player =  Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID));

        return type.createLog(
                HeadBuilder.getInstance().getCustomPlayerSkull(victim),
                        new Refactor("<player>", player.getName()),
                        new Refactor("<victim>", this.victim),
                        new Refactor("<amount>", this.amount),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date))
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.DRAIN;
    }
}
