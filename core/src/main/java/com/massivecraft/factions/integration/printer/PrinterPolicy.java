package com.massivecraft.factions.integration.printer;

import org.bukkit.entity.Player;

public interface PrinterPolicy {

    boolean shouldCancelPrinter(Player player);
}
