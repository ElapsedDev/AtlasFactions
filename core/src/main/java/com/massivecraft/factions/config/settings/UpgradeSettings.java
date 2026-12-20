package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.config.adapter.UpgradeAdapter;
import com.massivecraft.factions.modules.upgrades.FactionUpgrade;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import lombok.Getter;

import java.util.Collections;
import java.util.Map;

@Getter
public final class UpgradeSettings {

    @ConfigValue(value = "upgrade-settings.enabled", file = "menus.yml")
    private boolean enabled = true;

    @ConfigValue(value = "upgrade-settings.vault", file = "menus.yml")
    private boolean vault = true;

    @ConfigValue(value = "upgrade-settings.upgrade-menu.title", file = "menus.yml")
    private String title = "&6Upgrade Menu";

    @ConfigValue(value = "upgrade-settings.upgrade-menu.rows", file = "menus.yml")
    private int rows = 4;

    @ConfigValue(
            value = "upgrade-settings.upgrade-menu.upgrades",
            file = "menus.yml",
            adapter = UpgradeAdapter.class,
            writeDefault = false
    )
    private Map<UpgradeType, Map<Integer, FactionUpgrade>> upgrades = Collections.emptyMap();
}
