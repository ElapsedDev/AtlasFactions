package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.elapsed.objects.CachedPlayers;
import com.massivecraft.factions.relation.Relation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuntimeStateCleanupMockTest {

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
    void playerCleanupRemovesFlightAndTrackerState() {
        PlayerMock player = server.addPlayer("RuntimeState");
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        UUID playerId = player.getUniqueId();
        String factionId = UUID.randomUUID().toString();

        FlyControl.enableFly(fPlayer);
        TrackerUpdate.focus(factionId, playerId);
        TrackerUpdate.track(
                playerId,
                new CachedPlayers(Collections.singletonMap(UUID.randomUUID(), Relation.MEMBER))
        );

        assertTrue(FlyControl.isTracked(playerId));
        assertTrue(player.getAllowFlight());
        assertEquals(1, TrackerUpdate.getFocusedFactionCount());
        assertEquals(1, TrackerUpdate.getTrackedPlayerCount());

        plugin.clearPlayerRuntimeState(fPlayer);

        assertFalse(FlyControl.isTracked(playerId));
        assertFalse(player.getAllowFlight());
        assertEquals(0, TrackerUpdate.getFocusedFactionCount());
        assertEquals(0, TrackerUpdate.getTrackedPlayerCount());
    }

    @Test
    void positionStateClearsWithoutRetainingThePlayer() {
        PlayerMock player = server.addPlayer("PositionState");
        PositionCheckUpdate update = new PositionCheckUpdate();

        update.run();
        server.getScheduler().performOneTick();

        assertEquals(1, update.getTrackedPlayerCount());

        update.clearPlayer(player.getUniqueId());

        assertEquals(0, update.getTrackedPlayerCount());
    }

    @Test
    void trackerRemovesFocusForADeletedFaction() {
        PlayerMock player = server.addPlayer("MissingFocus");
        String missingFactionId = UUID.randomUUID().toString();

        TrackerUpdate.focus(missingFactionId, player.getUniqueId());
        new TrackerUpdate().run();
        server.getScheduler().performOneTick();

        assertNull(TrackerUpdate.getFocusedPlayer(missingFactionId));
    }

    @Test
    void pluginShutdownRestoresTrackedFlightState() {
        PlayerMock player = server.addPlayer("ShutdownFlight");
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

        FlyControl.enableFly(fPlayer);

        assertTrue(player.getAllowFlight());
        assertTrue(FlyControl.isTracked(player.getUniqueId()));

        server.getPluginManager().disablePlugin(plugin);

        assertFalse(player.getAllowFlight());
        assertFalse(FlyControl.isTracked(player.getUniqueId()));
    }
}
