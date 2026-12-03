package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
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
import java.util.Locale;

public class VaultManagerMenu extends Menu {

    private NumberFormat numberFormat;
    Player player;
    FPlayer fPlayer;
    Faction faction;

    public VaultManagerMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getVaultManagerTitle(),
                AtlasConfig.getInstance().getMenu().getVaultManagerRows(),
                MenuType.VAULT_MAIN
        );

        this.numberFormat = NumberFormat.getNumberInstance(Locale.US);
        this.player = player;
        this.fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = fPlayer.getFaction();

        init();
        menuUpdate(this::init);
    }

    public void init() {

        MenuSettings settings = AtlasConfig.getInstance().getMenu();
        ItemStack moneyShowcase = ItemLibrary.getInstance().create(
                ItemIcons.VAULT_MONEY,
                new Refactor("<amount>", numberFormat.format(faction.getBalance()))
        );

        setItem(settings.getMoneyVaultSlot(), moneyShowcase, event -> {
            new VaultMenu(player, VaultMenu.VaultType.MONEY).displayMenu();
        });

        ItemStack expShowcase = ItemLibrary.getInstance().create(
                ItemIcons.VAULT_EXP,
                new Refactor("<amount>", numberFormat.format(faction.getExp()))
        );

        setItem(settings.getExpVaultSlot(), expShowcase, event -> {
            new VaultMenu(player, VaultMenu.VaultType.EXP).displayMenu();
        });

        ItemStack tntShowcase = ItemLibrary.getInstance().create(
                ItemIcons.VAULT_TNT,
                new Refactor("<amount>", numberFormat.format(faction.getTNT()))
        );

        setItem(settings.getTntVaultSlot(), tntShowcase, event -> {
            new VaultMenu(player, VaultMenu.VaultType.TNT).displayMenu();
        });
    }
}
