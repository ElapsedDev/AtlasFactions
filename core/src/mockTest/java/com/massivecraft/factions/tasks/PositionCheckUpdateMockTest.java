package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.event.FPlayerEnteredFactionEvent;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PositionCheckUpdateMockTest {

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
    void firesOneTransitionAndSkipsMovementInsideTheSameChunk() {
        FactionsPlugin plugin = MockBukkit.load(FactionsPlugin.class);
        PlayerMock player = server.addPlayer("PositionFixture");
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction origin = Factions.getInstance().createFaction();
        Faction destination = Factions.getInstance().createFaction();
        Location oldLocation = new Location(player.getWorld(), 8, 64, 8);
        Location newLocation = new Location(player.getWorld(), 24, 64, 8);
        FLocation from = new FLocation(oldLocation);
        FLocation to = new FLocation(newLocation);
        AtomicInteger transitions = new AtomicInteger();

        fPlayer.setFaction(origin, false);
        fPlayer.setLastStoodAt(from);
        Board.getInstance().setFactionAt(origin, from);
        Board.getInstance().setFactionAt(destination, to);
        plugin.getConfig().set("faction-settings.title-bar.enabled", false);
        server.getPluginManager().registerEvents(new Listener() {

            @EventHandler
            public void onFactionChange(FPlayerEnteredFactionEvent event) {
                transitions.incrementAndGet();
            }
        }, plugin);

        boolean sendFactionChangeMessage = Conf.sendFactionChangeMessage;
        boolean ownedAreasEnabled = Conf.ownedAreasEnabled;

        try {
            Conf.sendFactionChangeMessage = false;
            Conf.ownedAreasEnabled = false;

            PositionCheckUpdate update = new PositionCheckUpdate();
            update.refreshPosition(player, oldLocation, newLocation);
            update.refreshPosition(player, newLocation, newLocation.clone().add(1, 0, 0));

            assertEquals(to, fPlayer.getLastStoodAt());
            assertEquals(1, transitions.get());
        } finally {
            Conf.sendFactionChangeMessage = sendFactionChangeMessage;
            Conf.ownedAreasEnabled = ownedAreasEnabled;
        }
    }
}
