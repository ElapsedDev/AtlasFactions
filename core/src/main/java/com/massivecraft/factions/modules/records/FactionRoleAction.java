package com.massivecraft.factions.modules.records;

import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.*;
import com.massivecraft.factions.structure.Role;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
public class FactionRoleAction implements FactionActionRecord {

    private final String UUID, victim, role;
    private final long date;

    public FactionRoleAction(Player player, OfflinePlayer victim, Role role) {
        this.UUID = player.getUniqueId().toString();
        this.victim = victim.getName();
        this.role = role.nicename;
        this.date = System.currentTimeMillis();
    }

    @Override
    public ItemStack getItemLog() {

        FactionAction type = FactionAction.ROLE;
        OfflinePlayer player =  Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID));

        return type.createLog(
                HeadBuilder.getInstance().getCustomPlayerSkull(victim),
                        new Refactor("<player>", player.getName()),
                        new Refactor("<victim>", this.victim),
                        new Refactor("<role>", this.role),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date))
        );
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.ROLE;
    }

}
