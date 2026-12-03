package com.massivecraft.factions;

import com.massivecraft.factions.persist.MemoryFPlayer;
import org.bukkit.Statistic;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockBukkitPlayerStateTest {

    private ServerMock server;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void memoryPlayerResolvesLiveBukkitPlayerAndStatistics() {
        PlayerMock player = server.addPlayer("FixturePlayer");
        TestFPlayer fPlayer = new TestFPlayer(player.getUniqueId().toString());
        player.setStatistic(Statistic.PLAYER_KILLS, 7);
        player.setStatistic(Statistic.DEATHS, 3);

        assertSame(player, fPlayer.getPlayer());
        assertTrue(fPlayer.isOnline());
        assertFalse(fPlayer.isOffline());
        assertEquals(7, fPlayer.getKills());
        assertEquals(3, fPlayer.getDeaths());
    }

    private static final class TestFPlayer extends MemoryFPlayer {

        TestFPlayer(String id) {
            super(id);
        }

        @Override
        public void remove() {
        }
    }
}
