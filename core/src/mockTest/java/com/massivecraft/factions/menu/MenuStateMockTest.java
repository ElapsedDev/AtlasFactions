package com.massivecraft.factions.menu;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuStateMockTest {

    private ServerMock server;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        Menu.clearAll();
    }

    @AfterEach
    void tearDown() {
        Menu.clearAll();
        MockBukkit.unmock();
    }

    @Test
    void snapshotCannotModifyTheOwnedRegistry() {
        PlayerMock player = server.addPlayer("MenuState");
        Menu menu = new Menu(player, "Menu", 1, MenuType.CONFIRM_DENY);

        menu.register();

        Collection<Menu> snapshot = Menu.snapshot();
        snapshot.clear();

        assertSame(menu, Menu.getMenu(player));
        assertEquals(1, Menu.getOpenMenuCount());

        Menu.clearPlayer(player.getUniqueId());

        assertNull(Menu.getMenu(player));
        assertEquals(0, Menu.getOpenMenuCount());
    }

    @Test
    void removedItemsCannotExecuteTheirPreviousHandlers() {
        PlayerMock player = server.addPlayer("RemovedExecutor");
        Menu menu = new Menu(player, "Menu", 1, MenuType.CONFIRM_DENY);
        AtomicInteger executions = new AtomicInteger();

        menu.setItem(0, Material.STONE, event -> executions.incrementAndGet());
        assertTrue(menu.execute(0, null));

        menu.removeItem(0);
        assertFalse(menu.execute(0, null));

        menu.setItem(1, Material.STONE, event -> executions.incrementAndGet());
        menu.removeItem(1, new ItemStack(Material.DIRT));
        assertFalse(menu.execute(1, null));
        assertEquals(1, executions.get());
    }
}
