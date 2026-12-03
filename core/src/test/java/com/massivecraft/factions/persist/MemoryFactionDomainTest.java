package com.massivecraft.factions.persist;

import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemoryFactionDomainTest {

    private TestFaction atlas;
    private TestFaction frontier;

    @BeforeEach
    void setUp() {
        atlas = new TestFaction("10");
        frontier = new TestFaction("11");
    }

    @Test
    void relationUsesMembershipAndTheMoreHostileFactionWish() {
        assertEquals(Relation.MEMBER, atlas.getRelationTo(atlas));

        atlas.setRelationWish(frontier, Relation.ALLY);
        frontier.setRelationWish(atlas, Relation.ALLY);
        assertEquals(Relation.ALLY, atlas.getRelationTo(frontier));

        frontier.setRelationWish(atlas, Relation.ENEMY);
        assertEquals(Relation.ENEMY, atlas.getRelationTo(frontier));
    }

    @Test
    void rolesRetainTheirOrderAndSupportedAliases() {
        assertEquals(Role.RECRUIT, atlas.getDefaultRole());
        atlas.setDefaultRole(Role.NORMAL);
        assertEquals(Role.NORMAL, atlas.getDefaultRole());

        assertEquals(Role.LEADER, Role.fromString("admin"));
        assertEquals(Role.MODERATOR, Role.fromString("mod"));
        assertEquals(Role.NORMAL, Role.fromString("member"));
        assertTrue(Role.COLEADER.isAtLeast(Role.MODERATOR));
        assertFalse(Role.RECRUIT.isAtLeast(Role.NORMAL));
    }

    @Test
    void permissionLookupDeniesMissingValuesAndReturnsAssignedAccess() {
        assertEquals(Access.DENY, atlas.getAccess((Role) null, PermissableAction.BUILD));
        assertEquals(Access.DENY, atlas.getAccess(Role.NORMAL, null));
        assertEquals(Access.DENY, atlas.getAccess(Role.NORMAL, PermissableAction.BUILD));

        assertTrue(atlas.setPermission(Role.NORMAL, PermissableAction.BUILD, Access.ALLOW));
        assertEquals(Access.ALLOW, atlas.getAccess(Role.NORMAL, PermissableAction.BUILD));
    }

    private static final class TestFaction extends MemoryFaction {

        TestFaction(String id) {
            super(id);
        }

        @Override
        public void resetPerms() {
        }

        @Override
        public void setDefaultPerms() {
        }
    }
}
