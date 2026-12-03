package com.massivecraft.factions.modules.records;

import org.bukkit.inventory.ItemStack;

public interface FactionActionRecord {

    ItemStack getItemLog();

    long getTimestamp();

    FactionAction getAction();

}
