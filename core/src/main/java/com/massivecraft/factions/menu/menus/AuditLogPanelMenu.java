package com.massivecraft.factions.menu.menus;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.records.FactionAction;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.logging.Level;

public class AuditLogPanelMenu extends Menu {

    private final Player player;
    private final Faction faction;

    public AuditLogPanelMenu(Player player) {
        super(
                player,
                AtlasConfig.getInstance().getMenu().getAuditLogTitle(),
                4,
                MenuType.AUDIT_LOG_PANEL
        );

        this.player = player;
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        this.faction = fPlayer.getFaction();

        init();

        menuUpdate(this::init);
    }

    public void init() {
        MenuSettings settings = AtlasConfig.getInstance().getMenu();

        for (FactionAction type : FactionAction.values()) {
            int logCount;

            try {
                logCount = Records.getInstance().getRecords(faction, type).size();
            } catch (Exception exception) {
                logCount = 0;
                FactionsPlugin.getInstance().getLogger().log(
                        Level.WARNING,
                        "Unable to count audit records for faction " + faction.getId()
                                + " and action " + type.name() + ". Showing zero records.",
                        exception
                );
            }

            int slot = settings.getAuditLogSlot(type);
            if (slot < 0 || slot >= getInventory().getSize()) continue;

            ItemStack item = type.createPanel(new Refactor("<amount-logged>", logCount));

            setItem(slot, item, event -> new AuditLogMenu(player, type).displayMenu());
        }

        fillEmpty(ItemLibrary.getInstance().create(ItemIcons.AUDIT_LOG_FILL));
    }
}
