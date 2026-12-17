package com.massivecraft.factions;

import com.massivecraft.factions.databases.MiscData;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.permissions.PermissionAttachment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public abstract class GameplayTest {

    protected ServerMock server;
    protected FactionsPlugin plugin;
    private Clock previousClock;

    @BeforeEach
    final void startServer() {
        previousClock = GameTime.clock;
        GameTime.clock = Clock.fixed(Instant.parse("2025-01-01T12:00:00Z"), ZoneOffset.UTC);
        clearServerData();
        server = MockBukkit.mock();
        plugin = MockBukkit.load(FactionsPlugin.class);
    }

    @AfterEach
    final void stopServer() {
        try {
            MockBukkit.unmock();
        } finally {
            GameTime.clock = previousClock;
            clearServerData();
        }
    }

    // Mock servers reuse the same plugin classes, including the static JSON stores and numeric faction IDs.
    private void clearServerData() {
        ValueData.snapshot().keySet().forEach(ValueData::remove);
        ValueData.replacePositions(Collections.emptyMap());
        MiscData.clearAll();
    }

    protected final PlayerMock player(String name, Permission... grants) {
        PlayerMock player = server.addPlayer(name);
        if (grants.length == 0) return player;
        PermissionAttachment attachment = player.addAttachment(plugin);
        for (Permission permission : grants) attachment.setPermission(permission.node, true);
        return player;
    }

    protected final FPlayer member(PlayerMock player) {
        return FPlayers.getInstance().getByPlayer(player);
    }

    protected final Faction create(PlayerMock founder, String tag) {
        dispatch(founder, "create " + tag);
        Faction faction = member(founder).getFaction();
        assertEquals(tag, faction.getTag(), () -> messages(founder));
        assertEquals(Role.LEADER, member(founder).getRole());
        return faction;
    }

    protected final void dispatch(CommandSender sender, String arguments) {
        String command = "f " + arguments;
        assertTrue(server.getCommandMap().dispatch(sender, command), command);
    }

    protected final String messages(PlayerMock player) {
        StringBuilder output = new StringBuilder();
        String line;
        while ((line = player.nextMessage()) != null) output.append(ChatColor.stripColor(line)).append('\n');
        return output.toString();
    }

    protected final void advance(Duration elapsed) {
        if (elapsed.isNegative()) throw new IllegalArgumentException("Time cannot move backwards");
        GameTime.clock = Clock.fixed(GameTime.clock.instant().plus(elapsed), ZoneOffset.UTC);
    }

    protected final void ticks(int count) {
        if (count < 0) throw new IllegalArgumentException("Tick count cannot be negative");
        for (int i = 0; i < count; i++) {
            advance(Duration.ofMillis(50));
            server.getScheduler().performOneTick();
        }
    }
}
