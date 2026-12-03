package com.massivecraft.factions.elapsed.objects;

import lombok.Getter;

@Getter
public final class ItemValue {

    private final String serialize, id;
    private final double price;

    public ItemValue(String id, String serialize, double price) {
        this.id = id;
        this.serialize = serialize;
        this.price = price;
    }
}
