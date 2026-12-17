package com.massivecraft.factions.commands;

import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

class CommandRoutingTest extends GameplayTest {

    @Test
    void registrationMatchesTheReviewedCommandList() throws IOException {
        List<String> expected;
        InputStream commands = getClass().getResourceAsStream("/commands.txt");
        assertNotNull(commands, "Missing core/src/mockTest/resources/commands.txt");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(commands, StandardCharsets.UTF_8))) {
            expected = reader.lines().filter(line -> !line.startsWith("#") && !line.isEmpty())
                    .collect(Collectors.toList());
        }
        List<String> actual = CommandRoute.discover(plugin.getBaseCommand()).stream()
                .map(CommandRoute::signature).sorted().collect(Collectors.toList());
        assertIterableEquals(expected, actual, "Check commands.txt for changes to aliases, arguments or access");
    }

    @Test
    void everyRegisteredPathHasExactlyOneHandler() {
        Set<String> paths = new HashSet<>();
        for (CommandRoute route : CommandRoute.discover(plugin.getBaseCommand())) {
            for (String path : route.paths) {
                assertTrue(paths.add(path.toLowerCase(Locale.ROOT)), "Duplicate registration for /f " + path);
            }
        }
    }

    @TestFactory
    List<DynamicTest> dispatchEveryPathAndCheckArgumentBoundaries() {
        PlayerMock leader = player("Leader");
        leader.setOp(true);
        member(leader).setFaction(Factions.getInstance().createFaction(), false);
        member(leader).setRole(Role.LEADER);
        plugin.setLocked(true);
        List<DynamicTest> cases = new ArrayList<>();
        for (CommandRoute route : CommandRoute.discover(plugin.getBaseCommand())) {
            for (String path : route.paths) {
                cases.add(dynamicTest("/f " + path, () -> checkPath(leader, path, route.command)));
            }
        }
        return cases;
    }

    private void checkPath(PlayerMock player, String path, FCommand command) {
        int min = command.requiredArgs.size();
        int max = min + command.optionalArgs.size();
        if (min > 0) expect(player, path, min - 1, "Incorrect Usage");
        if (command.requirements.errorOnManyArgs) expect(player, path, max + 1, "couldn't be found");

        // The lock check runs after routing, sender checks and argument validation.
        // This exercises valid signatures without executing administrative mutations.
        if (command.requirements.disableOnLock) {
            expect(player, path, min, "locked by an admin");
            if (max > min) expect(player, path, max, "locked by an admin");
            if (!command.requirements.errorOnManyArgs) expect(player, path, max + 2, "locked by an admin");
        } else {
            assertTrue(path.equals("lock") || path.equals("ahome"), path);
            assertTrue(command.validCall(new CommandContext(player, Collections.nCopies(min, "one"), "f")));
        }
    }

    private void expect(PlayerMock player, String path, int count, String expected) {
        messages(player);
        String args = String.join(" ", Collections.nCopies(count, "example"));
        dispatch(player, (path + " " + args).trim());
        String reply = messages(player);
        assertTrue(reply.contains(expected), () -> path + " with " + count + " args returned " + reply);
    }

    @Test
    void inviteListSharesPendingInvitesAndAccessWithShowInvites() {
        PlayerMock leader = player("Alice", Permission.CREATE);
        PlayerMock guest = player("Bob");
        create(leader, "Ember").invite(member(guest), member(leader));
        leader.addAttachment(plugin, Permission.LIST.node, false);
        leader.addAttachment(plugin, Permission.SHOW_INVITES.node, true);
        messages(leader);
        dispatch(leader, "showinvites");
        String pending = messages(leader);
        assertTrue(pending.contains("Bob"));
        dispatch(leader, "invite list");
        assertEquals(pending, messages(leader));
        assertTrue(member(leader).getFaction().isInvited(member(guest)));
        dispatch(leader, "deinvite Bob");
        messages(leader);
        dispatch(leader, "inv list");
        String empty = messages(leader);
        assertTrue(empty.contains("pending invites"));
        assertFalse(empty.contains("Bob"));
    }

    @Test
    void publicFactionListAccessDoesNotRevealInvites() {
        PlayerMock leader = player("Alice", Permission.CREATE, Permission.LIST);
        PlayerMock guest = player("Bob");
        create(leader, "Ember").invite(member(guest), member(leader));
        leader.addAttachment(plugin, Permission.SHOW_INVITES.node, false);
        messages(leader);
        dispatch(leader, "invite list");
        String denied = messages(leader);
        assertTrue(denied.contains("factions.showinvites"), denied);
        assertFalse(denied.contains("Bob"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"invite list", "showinvites", "deinvite", "deinvite Missing"})
    void malformedInviteIdsCannotCreatePlayersOrBlockSaves(String command) {
        PlayerMock leader = player("Alice", Permission.CREATE, Permission.SHOW_INVITES);
        PlayerMock guest = player("Bob");
        Faction faction = create(leader, "Ember");
        faction.invite(member(guest), member(leader));
        faction.getInvites().add(null);
        faction.getInvites().add("legacy-player-name");
        faction.getInvites().add("1-2-3-4-5");
        faction.getInvites().add("00000000-0000-0000-0000-00000000ABCD");
        Set<String> invites = new HashSet<>(faction.getInvites());
        FPlayers players = FPlayers.getInstance();
        int size = players.getAllFPlayers().size();
        messages(leader);

        assertAll(
                () -> dispatch(leader, command),
                () -> assertEquals(size, players.getAllFPlayers().size()),
                () -> players.save(true));
        String reply = messages(leader);
        assertTrue(reply.contains("Bob"), reply);
        assertFalse(reply.contains("legacy-player-name"));
        assertEquals(invites, faction.getInvites());
    }

    @Test
    void disabledFeaturesAreAbsentFromNewCommandTrees() {
        for (String feature : new String[] {"roster", "fly", "focus", "paypal"}) {
            ConfigurationTestFiles.set(plugin, "factions.yml", "commands." + feature, false);
        }
        AtlasConfig.getInstance().reload();
        FCmdRoot root = new FCmdRoot();
        assertFalse(root.subCommands.contains(root.cmdRoster));
        assertFalse(root.subCommands.contains(root.cmdFly));
        assertFalse(root.subCommands.contains(root.cmdFocus));
        assertFalse(root.subCommands.contains(root.cmdPaypalSee));
        assertFalse(root.subCommands.contains(root.cmdPaypalSet));
        assertTrue(root.subCommands.contains(root.cmdClaim));
    }

    @Test
    void inspectToggleUsesTheConditionalRoute() {
        PlayerMock leader = player("Alice", Permission.CREATE, Permission.INSPECT);
        create(leader, "Ember");
        CommandRoute.discover(plugin.getBaseCommand());
        dispatch(leader, "inspect");
        assertTrue(member(leader).isInspectMode());
        dispatch(leader, "ins");
        assertFalse(member(leader).isInspectMode());
    }

    @Test
    void tabCompletionRespectsNodesAndNestedPrefixes() {
        PlayerMock player = player("Alice");
        FCmdRoot root = plugin.getBaseCommand();
        String[] prefix = {"points", "g"};
        assertFalse(root.onTabComplete(player, plugin.getCommand("factions"), "f", prefix).contains("give"));
        player.addAttachment(plugin, Permission.MANAGE_POINTS.node, true);
        assertEquals(Collections.singletonList("give"),
                root.onTabComplete(player, plugin.getCommand("factions"), "f", prefix));
        assertFalse(root.onTabComplete(server.getConsoleSender(), plugin.getCommand("factions"), "f",
                new String[] {"roster", ""}).contains("add"));
    }

    @Test
    void rootAliasesAndLockRecovery() {
        assertSame(plugin.getBaseCommand(), plugin.getCommand("factions").getExecutor());
        PlayerMock admin = player("Staff");
        admin.setOp(true);
        assertTrue(server.getCommandMap().dispatch(admin, "factions lock on"));
        assertTrue(plugin.isLocked());
        dispatch(admin, "lock off");
        assertFalse(plugin.isLocked());
    }
}
