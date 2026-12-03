package com.massivecraft.factions.integration.permissions;

import com.massivecraft.factions.FactionsPlugin;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BukkitPermissionIntegrationMockTest {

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
    void bukkitRemainsAuthoritativeWhenMetadataProviderFails() {
        AtomicInteger externalChecks = new AtomicInteger();
        PermissionIntegration metadata = new FailingMetadataIntegration(externalChecks);
        BukkitPermissionIntegration permissions = new BukkitPermissionIntegration(
                plugin,
                metadata,
                plugin.getLogger()
        );
        PlayerMock player = server.addPlayer();
        player.addAttachment(plugin, "factions.admin", true);

        assertTrue(permissions.hasPermission(player, "factions.admin"));
        assertFalse(permissions.hasPermission(player, "factions.lock"));
        assertEquals(0, externalChecks.get());
        assertEquals(" ", permissions.getPrimaryGroup(player));
        assertEquals("hand over your admin rights", permissions.getPermissionDescription("factions.admin"));

        assertFalse(permissions.hasPermission(player, "factions.lock", true));
        assertNotNull(player.nextMessage());
    }

    private static final class FailingMetadataIntegration implements PermissionIntegration {

        private final AtomicInteger externalChecks;

        private FailingMetadataIntegration(AtomicInteger externalChecks) {
            this.externalChecks = externalChecks;
        }

        @Override
        public String getId() {
            return "failing-metadata";
        }

        @Override
        public String getName() {
            return "Failing metadata";
        }

        @Override
        public String getPrimaryGroup(OfflinePlayer player) {
            throw new IllegalStateException("synthetic group lookup failure");
        }

        @Override
        public String getPermissionDescription(String permission) {
            return "external description";
        }

        @Override
        public boolean hasPermission(CommandSender player, String permission) {
            externalChecks.incrementAndGet();
            return false;
        }

        @Override
        public boolean hasPermission(CommandSender player, String permission, boolean informIfNot) {
            externalChecks.incrementAndGet();
            return false;
        }
    }
}
