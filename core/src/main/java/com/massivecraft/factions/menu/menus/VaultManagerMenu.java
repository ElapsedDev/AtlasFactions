package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.misc.CmdVault;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.text.NumberFormat;
import java.util.Collections;
import java.util.Locale;

public class VaultManagerMenu extends Menu {

    private final NumberFormat numberFormat;
    private final Player player;
    private final Faction faction;

    public VaultManagerMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getVaultManagerTitle(),
                AtlasConfig.getInstance().getMenu().getVaultManagerRows(),
                MenuType.VAULT_MAIN
        );

        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);
        this.player = player;
        this.faction = FPlayers.getInstance().getByPlayer(player).getFaction();

        init();
        menuUpdate(this::init);
    }

    static boolean canView(Player player, Faction faction) {
        if (!player.isOnline() || !AtlasConfig.getInstance().getFaction().isVaultCommand()) return false;

        CommandContext context = new CommandContext(player, Collections.emptyList(), "vault");
        CmdVault command = FactionsPlugin.getInstance().getBaseCommand().cmdVault;
        return context.faction == faction && command.isEnabled(context)
                && command.requirements.computeRequirements(context, false);
    }

    private boolean checkAccess() {
        if (canView(player, faction)) return true;
        getInventory().clear();
        clearExecutors();
        if (Menu.getMenu(player) == this) player.closeInventory();
        return false;
    }

    private void open(VaultMenu.VaultType type) {
        if (!checkAccess()) return;
        if (type == VaultMenu.VaultType.TNT && !AtlasConfig.getInstance().getFaction().isTntVaultCommand()) return;
        new VaultMenu(player, type).displayMenu();
    }

    public void init() {
        if (!checkAccess()) return;

        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        ItemStack moneyShowcase = ItemLibrary.getInstance().create(
                ItemIcons.VAULT_MONEY,
                new Refactor("<amount>", numberFormat.format(faction.getBalance()))
        );

        setItem(settings.getMoneyVaultSlot(), moneyShowcase, event -> open(VaultMenu.VaultType.MONEY));

        ItemStack expShowcase = ItemLibrary.getInstance().create(
                ItemIcons.VAULT_EXP,
                new Refactor("<amount>", numberFormat.format(faction.getExp()))
        );

        setItem(settings.getExpVaultSlot(), expShowcase, event -> open(VaultMenu.VaultType.EXP));

        if (!AtlasConfig.getInstance().getFaction().isTntVaultCommand()) {
            removeItem(settings.getTntVaultSlot());
            return;
        }
        ItemStack tntShowcase = ItemLibrary.getInstance().create(
                ItemIcons.VAULT_TNT,
                new Refactor("<amount>", numberFormat.format(faction.getTNT()))
        );

        setItem(settings.getTntVaultSlot(), tntShowcase, event -> open(VaultMenu.VaultType.TNT));
    }
}
