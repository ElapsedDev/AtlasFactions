package com.massivecraft.factions.modules.records;

import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.*;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
public class FactionInviteAction implements FactionActionRecord {

    private final String UUID, victim;
    private final boolean status, alt;
    private final long date;

    public FactionInviteAction(Player player, OfflinePlayer victim, boolean status, boolean alt) {
        this.UUID = player.getUniqueId().toString();
        this.victim = victim.getName();
        this.status = status;
        this.alt = alt;
        this.date = System.currentTimeMillis();
    }

    @Override
    public ItemStack getItemLog() {

        FactionAction type = FactionAction.INVITE;
        OfflinePlayer player = Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID));

        return type.createLog(
                HeadBuilder.getInstance().getCustomPlayerSkull(victim),
                        new Refactor("<player>", player.getName()),
                        new Refactor("<victim>", victim),
                        new Refactor("<status>", status ? "&aInvited" : "&cUninvited"),
                        new Refactor("<type>", alt ? "Alt" : "Regular"),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date))
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.INVITE;
    }
}
