package com.massivecraft.factions.event;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import lombok.Getter;
import org.bukkit.block.Block;
import org.bukkit.event.Cancellable;
import org.bukkit.inventory.ItemStack;

public class FPlayerBlockCancelEvent extends FactionPlayerEvent implements Cancellable {

    private boolean cancelled = false;

    @Getter
    private Block block;
    @Getter
    private ItemStack itemstack;

    public FPlayerBlockCancelEvent(FPlayer p, Faction f, ItemStack itemStack, Block block) {
        super(f, p);

        this.itemstack = itemStack;
        this.block = block;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean c) {
        // Don't let them cancel factions disbanding.
        cancelled = c;
    }
}