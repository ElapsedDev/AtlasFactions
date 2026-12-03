package com.massivecraft.factions.elapsed.objects;

import com.massivecraft.factions.item.ItemKey;
import com.massivecraft.factions.item.ItemLibrary;
import lombok.AccessLevel;
import lombok.Getter;
import org.bukkit.Color;
import org.bukkit.inventory.ItemStack;

@Getter
public final class FlyParticle {

    private final Color color;

    @Getter(AccessLevel.NONE)
    private final ItemStack item;
    @Getter(AccessLevel.NONE)
    private final ItemKey itemKey;

    public FlyParticle(ItemStack itemStack, Color color) {
        this.color = color;
        this.item = itemStack.clone();
        this.itemKey = null;
    }

    public FlyParticle(ItemKey itemKey, Color color) {
        this.color = color;
        this.item = null;
        this.itemKey = itemKey;
    }

    public ItemStack getItem() {
        return itemKey == null ? item.clone() : ItemLibrary.getInstance().create(itemKey);
    }
}
