package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.misc.CmdUpgrades;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionSettings;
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

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class FactionUpgradeMenu extends Menu {

    // Vault and upgrade listeners may call back into a menu before the first payment completes.
    private static final Set<String> PENDING_PURCHASES = ConcurrentHashMap.newKeySet();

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
            if (!upgradeSettings.getUpgrades().containsKey(upgradeType) || !isAvailable(upgradeSettings, upgradeType)) {
                removeItem(entry.getSlot());
                continue;
            }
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
                String key = faction.getId() + ":" + upgradeType.name();
                if (!PENDING_PURCHASES.add(key)) return;
                try {
                    purchase(upgradeSettings, upgradeType, currentLevel, maxLevels, nextUpgrade.getCost());
                } finally {
                    PENDING_PURCHASES.remove(key);
                }
                init();
            });
        }

        fillEmpty(ItemLibrary.getInstance().create(ItemIcons.UPGRADE_FILL));
    }

    private boolean isAvailable(UpgradeSettings settings, UpgradeType type) {
        AtlasConfig config = AtlasConfig.getInstance();
        FactionSettings features = config.getFaction();
        if (config.getUpgrade() != settings || !settings.isEnabled()
                || !features.isUpgradesCommand() || fPlayer.getFaction() != faction) return false;

        switch (type) {
            case CHEST_STORAGE: return features.isChestCommand();
            case TNT_STORAGE: return features.isTntVaultCommand();
            case SHIELD_TIME: return config.getMenu().isShieldsEnabled() && features.isFactionShieldsCommand();
            case ALTS: return features.isAltCommand();
            case RAID_CLAIMS: return features.isRaidClaimsCommand();
            case WARPS: return features.isWarpCommand();
            default: return true;
        }
    }

    private boolean canPurchase(UpgradeSettings settings, UpgradeType type, int expected) {
        if (!isAvailable(settings, type)) return false;
        CommandContext context = new CommandContext(player, Collections.emptyList(), "upgrades");
        CmdUpgrades command = FactionsPlugin.getInstance().getBaseCommand().cmdUpgrades;
        FactionUpgrade current = faction.getUpgrade(type);
        return current != null && current.getLevel() == expected && context.faction == faction
                && command.isEnabled(context) && command.requirements.computeRequirements(context, true);
    }

    private void purchase(UpgradeSettings settings, UpgradeType type, int expected, int maxLevel, int cost) {
        if (cost < 0 || !canPurchase(settings, type, expected)) return;
        if (expected >= maxLevel) {
            TL.COMMAND_UPGRADES_MAXEDOUT.send(player);
            return;
        }
        if (settings.isVault()) {
            if (EconomyHook.getInstance().getBalance(player.getName()) < cost) {
                TL.COMMAND_SHOP_VAULT_NOTENOUGH.send(player);
                return;
            }
        } else if (faction.getPoints() < cost) {
            TL.COMMAND_SHOP_NOTENOUGH.send(player);
            return;
        }

        FactionUpgradeEvent event = new FactionUpgradeEvent(player, faction.getId(), type, expected + 1);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return;

        if (settings.isVault()) {
            if (!canPurchase(settings, type, expected)) return;
            if (!EconomyHook.getInstance().withdraw(player.getName(), cost)) {
                TL.COMMAND_VAULT_MONEY_FAILED.send(player);
                return;
            }
            faction.setUpgrade(type, event.getLevel());
        } else {
            synchronized (faction) {
                if (!canPurchase(settings, type, expected)) return;
                if (faction.getPoints() < cost) {
                    TL.COMMAND_SHOP_NOTENOUGH.send(player);
                    return;
                }
                faction.subtractPoints(cost);
                faction.setUpgrade(type, event.getLevel());
            }
        }
        TL.COMMAND_UPGRADES_PURCHASED.send(player, new Refactor("<upgrade>", type.name()),
                new Refactor("<points>", cost));
    }
}
