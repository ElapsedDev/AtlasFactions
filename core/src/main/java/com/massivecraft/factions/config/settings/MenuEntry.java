package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.item.ItemKey;
import com.massivecraft.factions.modules.missions.MissionType;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import lombok.Value;

import java.util.List;

public final class MenuEntry {

    private MenuEntry() {}

    @Value
    public static class Item implements ItemKey {
        String id;
        String path;
        int slot;
    }

    @Value
    public static class Shop implements ItemKey {
        String id;
        String path;
        int slot;
        int cost;
        List<String> commands;
    }

    @Value
    public static class CornerPanel implements ItemKey {
        String id;
        String path;
        int slot;
        int rows;
        List<Corner> corners;
    }

    @Value
    public static class Corner implements ItemKey {
        String id;
        String path;
        int slot;
        String location;
        List<String> regularLore;
        List<String> staffLore;
    }

    @Value
    public static class Mission {
        String id;
        ItemKey showcaseItem;
        ItemKey activeItem;
        int slot;
        MissionType type;
        List<String> rewards;
        int minimum;
        int maximum;
        String target;
    }

    @Value
    public static class Upgrade implements ItemKey {
        UpgradeType type;
        String path;
        int slot;
    }
}
