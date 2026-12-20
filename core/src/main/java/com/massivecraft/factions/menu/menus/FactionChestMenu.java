package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.misc.CmdChest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.Collections;

public class FactionChestMenu extends Menu {

    private final Player player;
    private final Faction faction;

    public FactionChestMenu(Player player, Faction faction) {
        super(player, AtlasConfig.getInstance().getFaction().getChestTitle().replace("<faction>", faction.getTag()), faction.getChestInventory().getSize() / 9, MenuType.FACTION_CHEST);

        this.player = player;
        this.faction = faction;

        init();

        menuUpdate(this::init);
    }

    public void init() {

        CommandContext context = new CommandContext(player, Collections.singletonList(faction.getTag()), "chest");
        CmdChest command = FactionsPlugin.getInstance().getBaseCommand().cmdChest;
        if (!player.isOnline() || !context.fPlayer.isAdminBypassing()
                || Factions.getInstance().getFactionById(faction.getId()) != faction
                || !command.isEnabled(context) || !command.requirements.computeRequirements(context, false)) {
            closePreview();
            return;
        }

        Inventory inventory = faction.getChestInventory();
        // An external viewer keeps a fixed-size copy when the faction buys a larger chest.
        if (inventory.getSize() != getInventory().getSize()) {
            closePreview();
            return;
        }

        for (int i = 0; i < inventory.getSize(); i++) {
            setItem(i, inventory.getItem(i));
        }
    }

    private void closePreview() {
        getInventory().clear();
        if (Menu.getMenu(player) == this) player.closeInventory();
    }
}
