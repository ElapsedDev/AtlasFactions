package com.massivecraft.factions.menu.menus;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.misc.CmdInventorySee;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;

public class InventorySeeMenu extends Menu {

    private final Player player;
    private final Player target;
    private final Faction faction;

    public InventorySeeMenu(Player player, Player target) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getInventorySeeTitle().replace("<player>", target.getName()),
                5,
                MenuType.INVENTORY_SEE
        );

        this.player = player;
        this.target = target;
        this.faction = FPlayers.getInstance().getByPlayer(player).getFaction();

        init();

        menuUpdate(this::init);
    }

    public void init() {

        CommandContext context = new CommandContext(player, Collections.singletonList(target.getName()), "invsee");
        CmdInventorySee command = FactionsPlugin.getInstance().getBaseCommand().cmdInventorySee;
        if (!player.isOnline() || !target.isOnline() || context.faction != faction
                || FPlayers.getInstance().getByPlayer(target).getFaction() != faction
                || !command.isEnabled(context) || !command.requirements.computeRequirements(context, false)) {
            getInventory().clear();
            if (Menu.getMenu(player) == this) player.closeInventory();
            return;
        }

        int slot = 0;

        for (ItemStack itemStack : target.getInventory().getContents()) {
            setItem(slot, itemStack);
            slot++;
        }

        int armorSlot = 36;

        for (int i = 0; i < 4; i++) {

            ItemStack armor = target.getInventory().getArmorContents()[i];

            setItem(armorSlot, (armor != null && armor.getType() != Material.AIR) ? armor : XMaterial.LIGHT_GRAY_STAINED_GLASS_PANE.parseItem());
            armorSlot++;
        }

        ItemStack health = ItemLibrary.getInstance().create(
                ItemIcons.INVENTORY_SEE_HEALTH,
                        new Refactor("<target>", target.getName()),
                        new Refactor("<health>", Math.round(target.getHealth()))
        );

        setItem(43, health);

        ItemStack hunger = ItemLibrary.getInstance().create(
                ItemIcons.INVENTORY_SEE_HUNGER,
                        new Refactor("<target>", target.getName()),
                        new Refactor("<hunger>", target.getFoodLevel())
        );

        setItem(44, hunger);
    }

}
