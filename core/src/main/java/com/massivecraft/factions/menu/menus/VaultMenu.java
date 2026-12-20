package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.util.EXPUtility;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import lombok.Getter;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.tnt.CmdTntDeposit;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.text.NumberFormat;
import java.util.Locale;

public class VaultMenu extends Menu {

    private final NumberFormat numberFormat;
    private final Player player;
    private final Faction faction;
    private final VaultType type;

    long current = 0;
    int increment = 0;

    public VaultMenu(Player player, VaultType type) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getVaultTitle(),
                AtlasConfig.getInstance().getMenu().getVaultRows(),
                MenuType.VAULT
        );

        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);
        this.player = player;
        this.faction = FPlayers.getInstance().getByPlayer(player).getFaction();
        this.type = type;

        init();
        menuUpdate(this::init);
    }

    private boolean checkAccess() {
        if (VaultManagerMenu.canView(player, faction)
                && (type != VaultType.TNT || AtlasConfig.getInstance().getFaction().isTntVaultCommand())) return true;

        getInventory().clear();
        clearExecutors();
        if (Menu.getMenu(player) == this) player.closeInventory();
        return false;
    }

    @Override
    public boolean execute(int slot, InventoryClickEvent event) {
        return checkAccess() && super.execute(slot, event);
    }

    public void init() {
        if (!checkAccess()) return;

        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        switch (type) {
            case EXP:
                this.increment = settings.getExpVaultIncrement();
                break;
            case TNT:
                this.increment = settings.getTntVaultIncrement();
                break;
            case MONEY:
                this.increment = settings.getMoneyVaultIncrement();
                break;
        }
        long amount = 0;

        switch (type) {
            case EXP:
                amount = faction.getExp();
                break;
            case TNT:
                amount = faction.getTNT();
                break;
            case MONEY:
                amount = (long) faction.getBalance();
                break;
        }

        Refactor[] placeholders = {
                        new Refactor("<amount>", numberFormat.format(amount)),
                        new Refactor("<current>", numberFormat.format(current)),
                        new Refactor("<increments>", numberFormat.format(increment)),
                        new Refactor("<type>", type.name())
        };

        ItemStack info = ItemLibrary.getInstance().create(
                ItemIcons.VAULT_INFORMATION,
                ItemLibrary.getInstance().create(type.getIcon()),
                placeholders
        );

        setItem(settings.getVaultInformationSlot(), info, event -> {

            if (event.isLeftClick()) transfer(true, true);
            else if (event.isRightClick()) transfer(false, true);
        });

        ItemStack add = ItemLibrary.getInstance().create(ItemIcons.VAULT_ADD, placeholders);
        setItem(settings.getVaultAddSlot(), add, event -> {
            this.current = Math.min(Integer.MAX_VALUE, current + Math.max(0, increment));
            init();
        });

        ItemStack remove = ItemLibrary.getInstance().create(ItemIcons.VAULT_REMOVE, placeholders);
        setItem(settings.getVaultRemoveSlot(), remove, event -> {

            if (current <= 0) return;

            this.current = Math.max(0L, current - Math.max(0, increment));
            init();
        });

        ItemStack withdraw = ItemLibrary.getInstance().create(ItemIcons.VAULT_WITHDRAW, placeholders);
        setItem(settings.getVaultWithdrawSlot(), withdraw, event -> transfer(true, false));

        ItemStack deposit = ItemLibrary.getInstance().create(ItemIcons.VAULT_DEPOSIT, placeholders);
        setItem(settings.getVaultDepositSlot(), deposit, event -> transfer(false, false));
    }

    private void transfer(boolean withdraw, boolean all) {
        String amount;
        if (type == VaultType.MONEY && all) {
            amount = "all";
        } else {
            long available;
            switch (type) {
                case MONEY:
                    available = (long) (withdraw ? faction.getBalance() : EconomyHook.getInstance().getBalance(player));
                    break;
                case EXP:
                    available = withdraw ? faction.getExp() : EXPUtility.getTotalExperience(player);
                    break;
                case TNT:
                    available = withdraw ? faction.getTNT() : Math.min(CmdTntDeposit.countTnt(player.getInventory()),
                            faction.getUpgrade(UpgradeType.TNT_STORAGE).getExpansion() - faction.getTNT());
                    break;
                default:
                    throw new IllegalStateException("Unknown vault type " + type);
            }
            long requested = Math.min(all ? Integer.MAX_VALUE : current, available);
            if (requested <= 0) return;
            amount = Long.toString(requested);
        }

        // Use the same permissions, feature settings, transfers and records as the typed command.
        FactionsPlugin.getInstance().getCommand("factions").execute(player, "factions",
                new String[]{type.getName(), withdraw ? "withdraw" : "deposit", amount});
        current = 0;
        init();
    }

    public enum VaultType {
        EXP("exp", ItemIcons.VAULT_EXP),
        MONEY("money", ItemIcons.VAULT_MONEY),
        TNT("tnt", ItemIcons.VAULT_TNT);

        @Getter
        private final String name;
        @Getter
        private final ItemIcons icon;

        VaultType(String name, ItemIcons icon) {
            this.name = name;
            this.icon = icon;
        }
    }

}
