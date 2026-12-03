package com.massivecraft.factions.structure;

import com.massivecraft.factions.Faction;
import org.bukkit.entity.Player;

public class FactionStrikeInfo {

    private String officer, faction, reason;
    private long time;

    public FactionStrikeInfo(Player player, Faction faction, String reason) {
        this.officer = player.getUniqueId().toString();
        this.faction = faction.getId();
        this.reason = reason;
        this.time = System.currentTimeMillis();
    }

    public String getOfficer() {
        return officer;
    }

    public String getFaction() {
        return faction;
    }

    public String getReason() {
        return reason;
    }

    public long getTime() {
        return time;
    }
}
