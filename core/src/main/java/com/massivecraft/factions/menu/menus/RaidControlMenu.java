package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.util.*;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class RaidControlMenu extends Menu {

    private Player player;

    public RaidControlMenu(Player player) {
        super(player, "Raid Control", 6, MenuType.RAID_CONTROL);

        this.player = player;

        menuUpdate(this::init);
    }

    public void init() {

        int counter = 0;
        RaidSettings settings = AtlasConfig.getInstance().getRaid();
        List<String> endMessages = settings.getEndMessages();
        int defaultPhase = settings.getDefaultPhase();

        for (Faction faction : Factions.getInstance().getAllFactions()) {

            if (!faction.isCurrentlyRaiding()) continue;

            ItemStack itemBuilder = ItemLibrary.getInstance().create(
                    ItemIcons.RAID_CONTROL,
                            new Refactor("<raider>", faction.getTag()),
                            new Refactor("<victim>", faction.getRaiding().getTag()),
                            new Refactor("<time-left>", Times.getDurationBreakdown((defaultPhase * 60 * 1000) - (System.currentTimeMillis() - faction.getRaiding().getRaidTimer()))),
                            new Refactor("<phase>", faction.getRaiding().getPhase().getName())
            );

            setItem(counter, itemBuilder, event -> {

                TL.message(faction, endMessages, new Refactor("<victim>", faction.getTag()));
                TL.message(faction.getRaiding(), endMessages, new Refactor("<victim>", faction.getTag()));

                faction.getRaiding().endRaidTimer();
                TL.COMMAND_RAIDCONTROL_DISABLED.send(player,
                        new Refactor("<faction>", faction.getRaiding().getTag()),
                        new Refactor("<raider>", faction.getTag()));
            });

            counter++;
        }

        fillEmptyBypass(XMaterial.GRAY_STAINED_GLASS_PANE.parseItem());
    }

}
