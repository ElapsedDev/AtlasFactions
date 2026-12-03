package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FactionsPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class FlyParticlesMockTest {

    private ServerMock server;
    private FactionsPlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void joinQuitAndReconciliationMaintainParticleMembership() {
        PlayerMock first = server.addPlayer("FirstPlayer");
        plugin = MockBukkit.load(FactionsPlugin.class);

        FlyParticles particles = plugin.getFlyParticles();
        assertNotNull(particles);
        assertEquals(1, particles.getTrackedPlayerCount());

        server.addPlayer("SecondPlayer");
        assertEquals(2, particles.getTrackedPlayerCount());

        particles.addPlayer(first);
        assertEquals(2, particles.getTrackedPlayerCount());

        first.disconnect();
        assertEquals(1, particles.getTrackedPlayerCount());

        particles.addPlayer(first);
        assertEquals(2, particles.getTrackedPlayerCount());

        particles.reconcilePlayers();
        assertEquals(1, particles.getTrackedPlayerCount());
    }
}
