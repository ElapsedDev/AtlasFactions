package com.massivecraft.factions.modules.records;

import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.util.*;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
public class FactionRotationAction implements FactionActionRecord {

    private final String UUID, victim;
    private final RotationReason reason;
    private final RotationGroup group;
    private final long date;

    public FactionRotationAction(Player player, OfflinePlayer victim, RotationReason reason, RotationGroup group) {
        this.UUID = player == null  ? "0" : player.getUniqueId().toString();
        this.victim = victim.getName();
        this.reason = reason;
        this.group = group;
        this.date = System.currentTimeMillis();
    }

    @Override
    public ItemStack getItemLog() {
        FactionAction type = FactionAction.ROTATION;
        String name = this.UUID.equalsIgnoreCase("0") ? "N/A" : Bukkit.getOfflinePlayer(java.util.UUID.fromString(this.UUID)).getName();

        return type.createLog(
                HeadBuilder.getInstance().getCustomPlayerSkull(victim),
                        new Refactor("<reason>", this.reason.name()),
                        new Refactor("<group>", this.group.name()),
                        new Refactor("<player>", name),
                        new Refactor("<victim>", this.victim),
                        new Refactor("<date>", Times.getDurationBreakdown(System.currentTimeMillis() - this.date))
        );
    }

    public enum RotationGroup {
        ROSTER,
        FACTION,
        ALT
    }

    public enum RotationReason {
        KICK,
        BAN,
        SELF_LEAVE,
        INVITATION
    }

    @Override
    public long getTimestamp() {
        return this.date;
    }

    @Override
    public FactionAction getAction() {
        return FactionAction.ROTATION;
    }

}
