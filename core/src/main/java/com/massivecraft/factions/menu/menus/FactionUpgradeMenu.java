package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.config.settings.UpgradeSettings;
import com.massivecraft.factions.event.FactionUpgradeEvent;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.upgrades.FactionUpgrade;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class FactionUpgradeMenu extends Menu {

    Player player;
    FPlayer fPlayer;
    Faction faction;

    public FactionUpgradeMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getUpgrade().getTitle(),
                AtlasConfig.getInstance().getUpgrade().getRows(),
                MenuType.FACTION_UPGRADE
        );

        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = this.fPlayer.getFaction();

        init();

        menuUpdate(this::init);
    }

    public void init() {
        UpgradeSettings upgradeSettings = AtlasConfig.getInstance().getUpgrade();
        MenuSettings menuSettings = AtlasConfig.getInstance().getMenu();

        for (MenuEntry.Upgrade entry : menuSettings.getUpgradeItems()) {
            UpgradeType upgradeType = entry.getType();
            if (!upgradeSettings.getUpgrades().containsKey(upgradeType)) continue;
            FactionUpgrade effective = faction.getUpgrade(upgradeType);
            if (effective == null) continue;
            int currentLevel = effective.getLevel();

            int maxLevels = upgradeSettings.getUpgrades().get(upgradeType).size() - 1;
            FactionUpgrade currentUpgrade = upgradeSettings.getUpgrades().get(upgradeType).get(currentLevel);
            FactionUpgrade nextUpgrade = currentLevel >= maxLevels
                    ? currentUpgrade
                    : upgradeSettings.getUpgrades().get(upgradeType).get(currentLevel + 1);
            if (currentUpgrade == null || nextUpgrade == null) continue;

            ItemStack showcase;
            if (upgradeType.getType() == UpgradeType.Type.MULTIPLIER) {
                showcase = ItemLibrary.getInstance().create(
                        entry,
                        new Refactor("<current-level>", currentLevel),
                        new Refactor("<max-level>", maxLevels),
                        new Refactor("<cost>", currentLevel >= maxLevels ? "Maxed Out" : String.valueOf(nextUpgrade.getCost())),
                        new Refactor("<next-multiplier>", nextUpgrade.getMultiplier()),
                        new Refactor("<next-chance>", nextUpgrade.getChance()),
                        new Refactor("<current-multiplier>", currentUpgrade.getMultiplier()),
                        new Refactor("<current-chance>", currentUpgrade.getChance())
                );
            } else {
                int bonus = effective.getExpansion() - currentUpgrade.getExpansion();
                long nextExpansion = Math.min(Integer.MAX_VALUE, (long) nextUpgrade.getExpansion() + bonus);
                showcase = ItemLibrary.getInstance().create(
                        entry,
                        new Refactor("<current-level>", currentLevel),
                        new Refactor("<max-level>", maxLevels),
                        new Refactor("<cost>", currentLevel >= maxLevels ? "Maxed Out" : String.valueOf(nextUpgrade.getCost())),
                        new Refactor("<next-expansion>", nextExpansion),
                        new Refactor("<current-expansion>", effective.getExpansion()),
                        new Refactor("<purchased-expansion>", currentUpgrade.getExpansion()),
                        new Refactor("<perk-expansion>", bonus)
                );
            }

            setItem(entry.getSlot(), showcase, event -> {

                if (currentLevel >= maxLevels) {
                    TL.COMMAND_UPGRADES_MAXEDOUT.send(player);
                    return;
                }

                if (upgradeSettings.isVault()) {
                    if (EconomyHook.getInstance().getBalance(player.getName()) < nextUpgrade.getCost()) {
                        TL.COMMAND_SHOP_VAULT_NOTENOUGH.send(player);
                        return;
                    }
                } else if (faction.getPoints() < nextUpgrade.getCost()) {
                    TL.COMMAND_SHOP_NOTENOUGH.send(player);
                    return;
                }

                FactionUpgradeEvent factionUpgradeEvent = new FactionUpgradeEvent(player, faction.getId(), upgradeType, currentLevel + 1);
                Bukkit.getServer().getPluginManager().callEvent(factionUpgradeEvent);

                if (factionUpgradeEvent.isCancelled()) return;

                if (upgradeSettings.isVault()) {
                    if (!EconomyHook.getInstance().withdraw(player.getName(), nextUpgrade.getCost())) {
                        TL.COMMAND_VAULT_MONEY_FAILED.send(player);
                        return;
                    }
                    faction.setUpgrade(upgradeType, factionUpgradeEvent.getLevel());
                } else if (!purchaseWithPoints(upgradeSettings, upgradeType, currentLevel, nextUpgrade.getCost(),
                        factionUpgradeEvent.getLevel())) {
                    init();
                    return;
                }

                TL.COMMAND_UPGRADES_PURCHASED.send(player, new Refactor("<upgrade>", upgradeType.name()), new Refactor("<points>", nextUpgrade.getCost()));

                init();
            });
        }

        fillEmpty(ItemLibrary.getInstance().create(ItemIcons.UPGRADE_FILL));
    }

    private boolean purchaseWithPoints(UpgradeSettings settings, UpgradeType type, int expected, int cost, int level) {
        // A listener or another region may have spent points or bought this tier during the event.
        synchronized (faction) {
            if (settings != AtlasConfig.getInstance().getUpgrade() || fPlayer.getFaction() != faction
                    || faction.getUpgrade(type).getLevel() != expected) return false;
            if (cost >= 0 && faction.getPoints() >= cost) {
                faction.subtractPoints(cost);
                faction.setUpgrade(type, level);
                return true;
            }
        }
        TL.COMMAND_SHOP_NOTENOUGH.send(player);
        return false;
    }

}
