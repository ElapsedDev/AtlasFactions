package com.massivecraft.factions.commands;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.integration.permissions.PermissionHook;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.command.CommandSender;
import org.bukkit.permissions.PermissionAttachment;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

class CommandPermissionTest extends GameplayTest {

    @ParameterizedTest
    @CsvSource({"ALLOW, DENY, Updated", "DENY, ALLOW, Original"})
    void descriptionUsesItsOwnAction(Access description, Access altInvite, String expected) {
        Faction faction = create(player("Alice", Permission.CREATE), "Ember");
        PlayerMock editor = player("Bob", Permission.DESCRIPTION);
        member(editor).setFaction(faction, false);
        member(editor).setRole(Role.NORMAL);
        faction.setDescription("Original");
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.DESCRIPTION, description));
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.ALT_INVITE, altInvite));

        dispatch(editor, "desc Updated");
        assertEquals(expected, faction.getDescription());
    }

    @ParameterizedTest
    @CsvSource({"true, false, 1", "false, true, 1", "true, false, 2", "false, true, 2"})
    void zoneUnclaimsRequireTheMatchingPermission(boolean safe, boolean war, int radius) {
        PlayerMock leader = player("Alice", Permission.CREATE, Permission.CLAIM_RADIUS);
        create(leader, "Ember");
        PermissionAttachment grants = leader.addAttachment(plugin);
        grants.setPermission(Permission.MANAGE_SAFE_ZONE.node, safe);
        grants.setPermission(Permission.MANAGE_WAR_ZONE.node, war);
        Board board = Board.getInstance();
        FLocation here = new FLocation(leader);

        board.setFactionAt(Factions.getInstance().getSafeZone(), here);
        dispatch(leader, "unclaim " + radius);
        ticks(5);
        assertEquals(safe, board.getFactionAt(here).isWilderness());
        board.setFactionAt(Factions.getInstance().getWarZone(), here);
        dispatch(leader, "declaim " + radius);
        ticks(5);
        assertEquals(war, board.getFactionAt(here).isWilderness());
    }

    @ParameterizedTest
    @CsvSource({"true, false", "false, true"})
    void experienceHelpAndBalanceUseVaultAccess(boolean vault, boolean alts) {
        PlayerMock leader = player("Alice", Permission.CREATE);
        Faction faction = create(leader, "Ember");
        faction.depositExp(30);
        PermissionAttachment grants = leader.addAttachment(plugin);
        grants.setPermission(Permission.VAULT.node, vault);
        grants.setPermission(Permission.ALTS.node, alts);
        grants.setPermission(Permission.EXP_ADMIN.node, false);
        messages(leader);

        dispatch(leader, "exp");
        assertEquals(vault, messages(leader).contains("Help for command"));
        dispatch(leader, "exp balance");
        assertEquals(vault, messages(leader).contains("30 EXP"));
        dispatch(leader, "exp add Ember 10");
        assertEquals(30, faction.getExp());
    }

    @TestFactory
    List<DynamicTest> everyNodeHonorsExplicitGrantsAndDenials() {
        PlayerMock player = player("Member");
        PermissionAttachment grant = player.addAttachment(plugin);
        Set<String> nodes = new TreeSet<>();
        for (Permission permission : Permission.values()) nodes.add(permission.node);
        for (org.bukkit.permissions.Permission permission : plugin.getDescription().getPermissions()) {
            nodes.add(permission.getName());
            nodes.addAll(permission.getChildren().keySet());
        }
        assertTrue(nodes.contains("factions.kit.admin"));
        List<DynamicTest> cases = new ArrayList<>();
        for (String node : nodes) {
            cases.add(dynamicTest(node, () -> {
                try {
                    grant.setPermission(node, true);
                    assertTrue(PermissionHook.getInstance().hasPermission(player, node));
                    grant.setPermission(node, false);
                    assertFalse(PermissionHook.getInstance().hasPermission(player, node));
                } finally {
                    grant.unsetPermission(node);
                }
            }));
        }
        return cases;
    }

    @Test
    void playerKitsDoNotIncludeStaffOrMaintenancePrivileges() {
        PlayerMock player = player("Member");
        assertFalse(Permission.BYPASS.has(player));
        assertFalse(Permission.RELOAD.has(player));
        PermissionAttachment kit = player.addAttachment(plugin, "factions.kit.halfmod", true);
        assertTrue(Permission.BYPASS.has(player));
        assertTrue(Permission.CHATSPY.has(player));
        assertFalse(Permission.RELOAD.has(player));
        kit.setPermission("factions.kit.admin", true);
        assertTrue(Permission.RELOAD.has(player));
        kit.remove();
        assertFalse(Permission.BYPASS.has(player));
        assertFalse(Permission.RELOAD.has(player));
    }

    @TestFactory
    List<DynamicTest> commandAccess() {
        Faction faction = Factions.getInstance().createFaction();
        PlayerMock outsider = player("Outsider");
        PlayerMock player = player("Member");
        member(player).setFaction(faction, false);
        PermissionAttachment grants = player.addAttachment(plugin);
        PermissionAttachment outsiderGrants = outsider.addAttachment(plugin);
        List<DynamicTest> cases = new ArrayList<>();
        for (CommandRoute route : CommandRoute.discover(plugin.getBaseCommand())) {
            CommandRequirements rules = route.command.requirements;
            cases.add(dynamicTest("/f " + route.name() + " (" + route.command.getClass().getSimpleName() + ")", () -> {
                String node = rules.permission.node;
                CommandSender console = server.getConsoleSender();
                assertEquals(!rules.playerOnly && console.hasPermission(node), allowed(rules, console));
                outsiderGrants.setPermission(node, true);
                if (rules.memberOnly) assertFalse(allowed(rules, outsider));
                else if (rules.role == null && rules.action == null) assertTrue(allowed(rules, outsider));

                checkRoles(rules, faction, player, grants);
                assertDenied(route, player, grants);
                try {
                    player.setOp(true);
                    assertTrue(allowed(rules, player));
                    player.setOp(false);
                    member(player).setIsAdminBypassing(true);
                    assertTrue(allowed(rules, player));
                } finally {
                    player.setOp(false);
                    member(player).setIsAdminBypassing(false);
                }
            }));
        }
        return cases;
    }

    private void checkRoles(CommandRequirements rules, Faction faction, PlayerMock player,
                            PermissionAttachment grants) {
        for (Role role : Role.values()) {
            member(player).setRole(role);
            grants.setPermission(rules.permission.node, false);
            if (rules.action == null) {
                assertFalse(allowed(rules, player), role.name());
                grants.setPermission(rules.permission.node, true);
                assertEquals(rules.role == null || role.value >= rules.role.value,
                        allowed(rules, player), role.name());
                continue;
            }

            // Action-based commands use faction policy in place of the Bukkit node.
            assertTrue(faction.setPermission(role, rules.action, Access.ALLOW));
            assertTrue(allowed(rules, player), role.name());
            grants.setPermission(rules.permission.node, true);
            assertTrue(faction.setPermission(role, rules.action, Access.DENY));
            assertEquals(role == Role.LEADER, allowed(rules, player), role.name());
        }
    }

    private void assertDenied(CommandRoute route, PlayerMock player, PermissionAttachment grants) {
        CommandRequirements rules = route.command.requirements;
        grants.setPermission(rules.permission.node, false);
        member(player).setRole(Role.RECRUIT);
        if (rules.action != null) {
            assertTrue(member(player).getFaction().setPermission(Role.RECRUIT, rules.action, Access.DENY));
        }
        assertFalse(allowed(rules, player));

        messages(player);
        String args = String.join(" ", Collections.nCopies(route.command.requiredArgs.size(), "example"));
        dispatch(player, (route.name() + " " + args).trim());
        String reply = messages(player);
        String denial = rules.action == null ? "do not have permission" : "does not allow you";
        assertTrue(reply.contains(denial), () -> route.name() + " returned " + reply);
    }

    private boolean allowed(CommandRequirements rules, CommandSender sender) {
        return rules.computeRequirements(new CommandContext(sender, Collections.emptyList(), "f"), false);
    }

    @TestFactory
    List<DynamicTest> factionActionOverrides() {
        Faction faction = Factions.getInstance().createFaction();
        Faction other = Factions.getInstance().createFaction();
        PlayerMock player = player("Recruit");
        PlayerMock visitor = player("Visitor");
        member(visitor).setFaction(other, false);
        faction.setRelationWish(other, Relation.ALLY);
        other.setRelationWish(faction, Relation.ALLY);
        member(player).setFaction(faction, false);
        member(player).setRole(Role.RECRUIT);
        List<DynamicTest> cases = new ArrayList<>();
        for (PermissableAction action : PermissableAction.values()) {
            cases.add(dynamicTest(action.name(), () -> {
                for (Access access : Access.values()) {
                    assertTrue(faction.setPermission(Role.RECRUIT, action, access));
                    assertTrue(faction.setPermission(Relation.ALLY, action, access));
                    assertTrue(faction.setPermission(Relation.ENEMY, action, access));
                    assertEquals(access, faction.getAccess(member(player), action));
                    assertEquals(access, faction.getAccess(member(visitor), action));
                    try {
                        other.setRelationWish(faction, Relation.ENEMY);
                        assertEquals(Access.DENY, faction.getAccess(member(visitor), action));
                    } finally {
                        other.setRelationWish(faction, Relation.ALLY);
                    }
                }
            }));
        }
        return cases;
    }
}
