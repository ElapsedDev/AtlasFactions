package com.massivecraft.factions.event;

import com.massivecraft.factions.Faction;
import org.bukkit.entity.Player;

public class FactionDisguiseEvent extends FactionEvent {


    private final Player sender;

    public FactionDisguiseEvent(Player sender, Faction faction) {
        super(faction);
        this.sender = sender;
    }

    /**
     * Get the id of the faction.
     *
     * @return id of faction as String
     * @deprecated use getFaction().getId() instead.
     */
    @Deprecated
    public String getFactionId() {
        return getFaction().getId();
    }

    /**
     * Get the tag of the faction.
     *
     * @return tag of faction as String
     * @deprecated use getFaction().getTag() instead.
     */
    @Deprecated
    public String getFactionTag() {
        return getFaction().getTag();
    }

    /**
     * Get the Player involved in this event.
     *
     * @return player from FPlayer.
     * @deprecated use getfPlayer().getPlayer() instead.
     */
    @Deprecated
    public Player getPlayer() {
        return sender;
    }

}