package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.event.FPlayerJoinEvent;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MembershipTest extends GameplayTest {

    private PlayerMock leader;
    private PlayerMock guest;
    private Faction faction;

    @BeforeEach
    void foundFaction() {
        leader = player("Alice", Permission.CREATE, Permission.ADMIN, Permission.MOD,
                Permission.COLEADER, Permission.RELATION, Permission.TITLE);
        guest = player("Bob", Permission.CREATE, Permission.JOIN, Permission.LEAVE, Permission.ALTS,
                Permission.RELATION);
        faction = create(leader, "Ember");
    }

    @Test
    void closedFactionRequiresRosterAndAnOutstandingInvitation() {
        dispatch(leader, "invite Bob");
        assertFalse(faction.isInvited(member(guest)));
        inviteGuest();
        dispatch(leader, "deinvite Bob");
        assertFalse(faction.isInvited(member(guest)));
        dispatch(guest, "join Ember");
        assertFalse(member(guest).hasFaction());
        dispatch(leader, "invite Bob");
        dispatch(guest, "join Ember");
        assertEquals(faction, member(guest).getFaction(), () -> messages(guest));
        assertFalse(faction.isInvited(member(guest)));
        dispatch(guest, "leave");
        assertFalse(member(guest).hasFaction());
    }

    @Test
    void movingAnotherPlayerAssignsTheStartingRoleToTheJoiningMember() {
        leader.addAttachment(plugin, Permission.JOIN.node, true);
        leader.addAttachment(plugin, Permission.JOIN_ANY.node, true);
        dispatch(leader, "join Ember Bob");
        assertEquals(faction, member(guest).getFaction(), () -> messages(leader));
        assertEquals(Role.RECRUIT, member(guest).getRole());
        assertEquals(Role.LEADER, member(leader).getRole());
    }

    @Test
    void cancelledJoinPreservesTheInviteAndBothMembershipLists() {
        inviteGuest();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void deny(FPlayerJoinEvent event) {
                event.setCancelled(true);
            }
        }, plugin);
        dispatch(guest, "join Ember");
        assertFalse(member(guest).hasFaction());
        assertEquals(1, faction.getFPlayers().size());
        assertTrue(faction.isInvited(member(guest)));
    }

    @Test
    void roleChangesAndLeadershipTransferRespectHierarchy() {
        dispatch(leader, "defaultrole recruit");
        inviteGuest();
        dispatch(guest, "join Ember");
        assertEquals(Role.RECRUIT, member(guest).getRole(), () -> messages(guest));
        dispatch(leader, "promote Bob");
        assertEquals(Role.NORMAL, member(guest).getRole());
        dispatch(leader, "demote Bob");
        assertEquals(Role.RECRUIT, member(guest).getRole());
        dispatch(leader, "mod Bob");
        assertEquals(Role.MODERATOR, member(guest).getRole(), () -> messages(leader));
        dispatch(leader, "title Bob Builder");
        assertEquals("Builder", member(guest).getTitle());
        dispatch(leader, "co Bob");
        assertEquals(Role.COLEADER, member(guest).getRole());
        faction.setPermission(Role.COLEADER, PermissableAction.KICK, Access.ALLOW);
        dispatch(guest, "kick Alice");
        assertEquals(member(leader), faction.getFPlayerLeader());
        dispatch(leader, "leader Bob");
        assertEquals(member(guest), faction.getFPlayerLeader());
        assertEquals(Role.COLEADER, member(leader).getRole());
    }

    @Test
    void banBlocksOpenJoinAndKickRemovesOnlyTheTarget() {
        inviteGuest();
        dispatch(leader, "ban Bob");
        assertTrue(faction.isBanned(member(guest)));
        dispatch(leader, "open yes");
        assertTrue(faction.getOpen());
        dispatch(guest, "join Ember");
        assertFalse(member(guest).hasFaction());
        dispatch(leader, "unban Bob");
        assertFalse(faction.isBanned(member(guest)));
        dispatch(guest, "join Ember");
        assertEquals(faction, member(guest).getFaction(), () -> messages(guest));
        dispatch(leader, "kick Bob");
        assertFalse(member(guest).hasFaction());
        assertEquals(1, faction.getFPlayers().size());
    }

    @Test
    void rosterRotationCooldownStopsASecondRemovalUntilItsDeadline() {
        PlayerMock other = player("Casey");
        guest.disconnect();
        other.disconnect();
        dispatch(leader, "roster add Bob");
        dispatch(leader, "roster add Casey");
        assertEquals(3, faction.getRoster().size());
        dispatch(leader, "roster remove Bob");
        assertFalse(faction.getRoster().containsKey(member(guest).getId()), () -> messages(leader));
        long cooldown = AtlasConfig.getInstance().getMenu().getRosterRotationCooldown();
        advance(Duration.ofMillis(cooldown - 1));
        dispatch(leader, "roster remove Casey");
        assertTrue(faction.getRoster().containsKey(member(other).getId()));
        advance(Duration.ofMillis(1));
        dispatch(leader, "roster remove Casey");
        assertFalse(faction.getRoster().containsKey(member(other).getId()));
    }

    @Test
    void alternateAccountsHaveTheirOwnAdmissionAndRemoval() {
        dispatch(leader, "alt open");
        assertTrue(faction.isAltOpen());
        dispatch(leader, "alt close");
        assertFalse(faction.isAltOpen());
        dispatch(leader, "alt invite Bob");
        assertTrue(faction.altInvited(member(guest)));
        dispatch(leader, "alt revoke Bob");
        dispatch(guest, "alt join Ember");
        assertFalse(member(guest).hasFaction());
        dispatch(leader, "alt invite Bob");
        dispatch(guest, "alt join Ember");
        assertTrue(member(guest).isAlt(), () -> messages(guest));
        assertTrue(faction.getAltPlayers().contains(member(guest)));
        dispatch(leader, "alt kick Bob");
        assertFalse(member(guest).hasFaction());
        assertTrue(faction.getAltPlayers().isEmpty());
    }

    @Test
    void renameRejectsDuplicateTagsAndUpdatesLookups() {
        create(guest, "Glacier");
        dispatch(leader, "tag Glacier");
        assertEquals("Ember", faction.getTag());
        dispatch(leader, "rename River");
        assertEquals("River", faction.getTag(), () -> messages(leader));
        assertFalse(Factions.getInstance().isTagTaken("Ember"));
        assertTrue(Factions.getInstance().isTagTaken("River"));
        dispatch(leader, "desc Our new home");
        assertEquals("Our new home", faction.getDescription());
    }

    @Test
    void neutralReplacesAnExistingStanceEvenWhenTheDefaultIsEnemy() {
        Faction other = create(guest, "Glacier");
        assertEquals(Relation.ENEMY, faction.getRelationWish(other));
        dispatch(leader, "neutral Glacier");
        dispatch(guest, "neutral Ember");
        assertEquals(Relation.NEUTRAL, faction.getRelationTo(other));
        dispatch(leader, "enemy Glacier");
        assertEquals(Relation.ENEMY, other.getRelationTo(faction));
        dispatch(leader, "neutral Glacier");
        assertEquals(Relation.NEUTRAL, faction.getRelationWish(other));
        assertEquals(Relation.NEUTRAL, other.getRelationTo(faction));

        Factions.getInstance().save(true);
        Faction saved = plugin.getBackend().createFactionsStore().load().get(faction.getId());
        assertEquals(Relation.NEUTRAL, saved.getRelationWish(other));
        assertEquals(Relation.ENEMY, saved.getRelationWish(Factions.getInstance().createFaction()));
    }

    @Test
    void diplomacyHonorsCapsAndRequiresMutualAgreementToBecomeAllies() {
        Faction other = create(guest, "Glacier");
        dispatch(leader, "ally Glacier");
        assertNotEquals(Relation.ALLY, faction.getRelationWish(other));
        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.max-relations.enabled", false);
        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.default-relation", "neutral");
        AtlasConfig.getInstance().reload();
        dispatch(leader, "ally Glacier");
        assertEquals(Relation.ALLY, faction.getRelationWish(other));
        assertNotEquals(Relation.ALLY, faction.getRelationTo(other));
        dispatch(guest, "ally Ember");
        assertEquals(Relation.ALLY, faction.getRelationTo(other));
        dispatch(guest, "truce Ember");
        assertEquals(Relation.TRUCE, faction.getRelationTo(other));
        dispatch(leader, "neutral Glacier");
        assertEquals(Relation.NEUTRAL, other.getRelationTo(faction));
        dispatch(guest, "enemy Ember");
        assertEquals(Relation.ENEMY, faction.getRelationTo(other));
    }

    private void inviteGuest() {
        dispatch(leader, "roster add Bob");
        assertTrue(faction.getRoster().containsKey(member(guest).getId()), () -> messages(leader));
        dispatch(leader, "invite Bob");
        assertTrue(faction.isInvited(member(guest)), () -> messages(leader));
    }
}
