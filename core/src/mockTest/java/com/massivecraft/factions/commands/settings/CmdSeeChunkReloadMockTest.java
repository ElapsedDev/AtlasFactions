package com.massivecraft.factions.commands.settings;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.listeners.FactionRegionListener;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.spi.TaskScheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CmdSeeChunkReloadMockTest {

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
    void reloadRestartsActiveTaskOnlyWhenConfigurationChanges() {
        CmdSeeChunk command = plugin.getBaseCommand().cmdSeeChunk;
        UUID playerId = server.addPlayer("ChunkTester").getUniqueId();

        assertTrue(command.isEnabled());
        assertEquals(5L, command.getInterval());
        assertNull(command.getTask());

        command.enable(playerId);
        command.reconfigure(true, command.getInterval());

        TaskScheduler.TaskHandle original = command.getTask();
        assertNotNull(original);

        ConfigurationTestFiles.set(
                plugin,
                "factions.yml",
                "faction-settings.see-chunk.interval",
                12L
        );

        assertTrue(server.dispatchCommand(server.getConsoleSender(), "f reload"));
        assertTrue(original.isCancelled());
        assertEquals(12L, command.getInterval());
        assertNotSame(original, command.getTask());

        TaskScheduler.TaskHandle unchanged = command.getTask();
        assertTrue(server.dispatchCommand(server.getConsoleSender(), "f reload"));
        assertSame(unchanged, command.getTask());

        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.see-chunk", false);

        assertTrue(server.dispatchCommand(server.getConsoleSender(), "f reload"));
        assertFalse(command.isEnabled());
        assertTrue(unchanged.isCancelled());
        assertNull(command.getTask());
        assertEquals(0, command.getActivePlayerCount());
    }

    @Test
    void playerQuitRemovesSeeChunkMenuAndRegionState() {
        PlayerMock player = server.addPlayer("QuitState");
        CmdSeeChunk command = plugin.getBaseCommand().cmdSeeChunk;
        Menu menu = new Menu(player, "State", 1, MenuType.CONFIRM_DENY);

        command.enable(player.getUniqueId());
        menu.register();
        FactionRegionListener.getOrCreateSelection(player.getUniqueId());

        player.disconnect();

        assertFalse(command.isActive(player.getUniqueId()));
        assertNull(Menu.getMenu(player));
        assertNull(FactionRegionListener.getSelection(player.getUniqueId()));
    }
}
