package com.massivecraft.factions.listeners;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.menu.menus.FactionWarpMenu;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CachedConfigurationReloadMockTest {

    private ServerMock server;
    private FactionsPlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(FactionsPlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void factionChestReadsTitleFromCurrentConfigurationWhenReopened() {
        PlayerMock player = server.addPlayer("ChestTester");
        Faction faction = Factions.getInstance().createFaction();
        faction.setTag("River");

        update("chest-settings.title", "&aOld <faction>");
        player.openInventory(faction.getChestInventory());
        assertTrue(player.getOpenInventory().getTitle().contains("Old River"));
        player.closeInventory();

        update("chest-settings.title", "&bReloaded <faction>");
        player.openInventory(faction.getChestInventory());
        assertTrue(player.getOpenInventory().getTitle().contains("Reloaded River"));
    }

    @Test
    void factionWarpMenuRefreshReadsCurrentConfiguration() {
        PlayerMock player = server.addPlayer("WarpTester");

        update("warp-settings.warp-menu.fill.title", "&aOld Fill");
        FactionWarpMenu menu = new FactionWarpMenu(player);
        assertTrue(displayName(menu.getInventory().getItem(0)).contains("Old Fill"));

        update("warp-settings.warp-menu.fill.title", "&bReloaded Fill");
        menu.init();
        assertTrue(displayName(menu.getInventory().getItem(0)).contains("Reloaded Fill"));
    }

    private void update(String path, Object value) {
        String fileName = path.startsWith("warp-settings") ? "menus.yml" : "factions.yml";
        ConfigurationTestFiles.set(plugin, fileName, path, value);
        AtlasConfig.getInstance().reload();
    }

    private String displayName(ItemStack itemStack) {
        assertNotNull(itemStack);
        assertNotNull(itemStack.getItemMeta());
        return itemStack.getItemMeta().getDisplayName();
    }
}
