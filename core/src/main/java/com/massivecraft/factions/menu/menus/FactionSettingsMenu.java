package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.menu.menus.SettingsMenu.FactionSettings;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class FactionSettingsMenu extends Menu {

    Player player;
    FPlayer fPlayer;
    Faction faction;

    public FactionSettingsMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getPlayerSettingsTitle(),
                AtlasConfig.getInstance().getMenu().getPlayerSettingsRows(),
                MenuType.FACTION_SETTINGS
        );

        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = this.fPlayer.getFaction();

        init();

        menuUpdate(this::init);
    }


    private boolean available(FactionSettings setting) {
        return setting != FactionSettings.SPAWNER_MONITOR || AtlasConfig.getInstance().getFaction().isSpawnerMonitorCommand();
    }

    public void init() {

        for (MenuEntry.Item entry : AtlasConfig.getInstance().getMenu().getPlayerSettings()) {
            FactionSettings setting = FactionSettings.valueOf(entry.getId());
            if (!available(setting)) {
                removeItem(entry.getSlot());
                continue;
            }
            boolean status = fPlayer.getSetting(setting);

            ItemStack itemStack = ItemLibrary.getInstance().create(
                    entry,
                    new Refactor("<status>", status ? "&aEnabled" : "&cDisabled")
            );

            setItem(entry.getSlot(), itemStack, event -> {
                if (!available(setting)) return;
                fPlayer.toggleSetting(setting);
                TL.COMMAND_SETTINGS_CHANGED.send(player, new Refactor("<setting>", setting.name()), new Refactor("<status>", fPlayer.getSetting(setting) ? "&aEnabled" : "&cDisabled"));
                init();
            });
        }

    }

}
