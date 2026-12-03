package com.massivecraft.factions.integration.printer;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import org.bukkit.entity.Player;

final class BukkitPrinterPolicy implements PrinterPolicy {

    @Override
    public boolean shouldCancelPrinter(Player player) {
        if (player == null) return true;

        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        if (fPlayer == null) return true;

        Faction faction = fPlayer.getFaction();
        return faction == null || faction.getRaider() != null;
    }
}
