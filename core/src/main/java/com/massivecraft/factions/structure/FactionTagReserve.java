package com.massivecraft.factions.structure;

import lombok.Getter;

@Getter
public class FactionTagReserve {

    private String player, faction;

    public FactionTagReserve(String player, String faction) {
        this.player = player;
        this.faction = faction;
    }

}
