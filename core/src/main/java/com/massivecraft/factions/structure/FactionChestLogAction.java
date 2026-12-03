package com.massivecraft.factions.structure;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.inventory.ItemStack;

@Getter @Setter
public class FactionChestLogAction {

    private String user;
    private String time;
    private int amount;
    private boolean taken;
    private String itemStack, title;


    public FactionChestLogAction(String user, String time, int amount, ItemStack itemStack, boolean taken) {
        this.user = user;
        this.time = time;
        this.amount = amount;
        this.itemStack = itemStack.getType().name();
        this.title = itemStack.hasItemMeta() && itemStack.getItemMeta().hasDisplayName() ? itemStack.getItemMeta().getDisplayName() : itemStack.getType().name();
        this.taken = taken;
    }

}