package com.massivecraft.factions.event;

import com.massivecraft.factions.Factions;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;

@Getter
public class FactionUpgradeEvent extends FactionEvent implements Cancellable {

    private boolean cancelled = false;
    private UpgradeType type;
    @Setter
    private int level;
    private Player player;

    public FactionUpgradeEvent(Player player, String factionID, UpgradeType type, int level) {
        super(Factions.getInstance().getFactionById(factionID));

        this.player = player;
        this.level = level;
        this.type = type;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean b) {
        cancelled = b;
    }
}
