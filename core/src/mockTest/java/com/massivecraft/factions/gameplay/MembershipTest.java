package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionData;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.event.FPlayerJoinEvent;
import com.massivecraft.factions.event.FPlayerLeaveEvent;
import com.massivecraft.factions.event.FactionRenameEvent;
import com.massivecraft.factions.message.AtlasMessage;
import com.massivecraft.factions.message.BukkitMessageDispatcher;
import com.massivecraft.factions.message.MessageDispatcher;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MembershipTest extends GameplayTest {

    private PlayerMock leader;
    private PlayerMock guest;
    private Faction faction;
    private int previousLimit;

    @BeforeEach
    void foundFaction() {
        previousLimit = Conf.factionMemberLimit;
        leader = player("Alice", Permission.CREATE, Permission.ADMIN, Permission.MOD,
                Permission.COLEADER, Permission.RELATION, Permission.TITLE);
        guest = player("Bob", Permission.CREATE, Permission.JOIN, Permission.LEAVE, Permission.ALTS,
                Permission.RELATION);
        faction = create(leader, "Ember");
    }

    @AfterEach
    void restoreMemberLimit() {
        Conf.factionMemberLimit = previousLimit;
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
    void disablingRosterRemovesTheRosterRequirementButKeepsTheInvitationCheck() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.roster", false);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "roster add Bob");
        assertFalse(faction.getRoster().containsKey(member(guest).getId()));
        dispatch(guest, "join Ember");
        assertFalse(member(guest).hasFaction());
        dispatch(leader, "invite Bob");
        assertTrue(faction.isInvited(member(guest)));
        dispatch(guest, "join Ember");
        assertEquals(faction, member(guest).getFaction());
    }

    @Test
    void fullOpenFactionWithoutRosterCannotLoseItsOfflineMember() {
        inviteGuest();
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.roster", false);
        AtlasConfig.getInstance().reload();
        dispatch(guest, "join Ember");
        assertEquals(faction, member(guest).getFaction());
        dispatch(leader, "open yes");
        assertTrue(guest.disconnect());
        PlayerMock outsider = player("Casey", Permission.JOIN);
        Conf.factionMemberLimit = 2;
        dispatch(outsider, "join Ember");
        assertFalse(member(outsider).hasFaction());
        assertEquals(faction, member(guest).getFaction());
    }

    @Test
    void rosterRotationNeverReplacesTheOfflineLeader() {
        inviteGuest();
        assertTrue(leader.disconnect());
        Conf.factionMemberLimit = 1;
        dispatch(guest, "join Ember");
        assertFalse(member(guest).hasFaction());
        assertEquals(member(leader), faction.getFPlayerLeader());
        assertTrue(faction.isInvited(member(guest)));
    }

    @Test
    void rosterRotationHonorsCancellationAndOnlyReplacesAnOfflineMember() {
        inviteGuest();
        dispatch(guest, "join Ember");
        PlayerMock replacement = player("Casey", Permission.JOIN);
        dispatch(leader, "roster add Casey");
        dispatch(leader, "invite Casey");
        assertTrue(guest.disconnect());
        Listener veto = new Listener() {
            @EventHandler
            public void stopRotation(FPlayerLeaveEvent event) {
                if (event.getfPlayer() == member(guest)) event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(veto, plugin);
        Conf.factionMemberLimit = 2;
        dispatch(replacement, "join Ember");
        assertEquals(faction, member(guest).getFaction());
        assertFalse(member(replacement).hasFaction());
        assertTrue(faction.isInvited(member(replacement)));
        HandlerList.unregisterAll(veto);
        dispatch(replacement, "join Ember");
        assertFalse(member(guest).hasFaction());
        assertEquals(faction, member(replacement).getFaction());
        assertEquals(member(leader), faction.getFPlayerLeader());
    }

    @Test
    void delegatedJoinChecksTheJoiningPlayersBanAndRosterAndReportsThatPlayer() {
        PlayerMock helper = player("Casey", Permission.JOIN, Permission.JOIN_OTHERS);
        assertFalse(helper.hasPermission(Permission.JOIN_ANY.node));
        dispatch(leader, "open yes");
        dispatch(leader, "ban Bob");
        assertTrue(faction.isBanned(member(guest)));
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.roster", false);
        AtlasConfig.getInstance().reload();
        dispatch(helper, "join Ember Bob");
        assertFalse(member(guest).hasFaction());

        dispatch(leader, "unban Bob");
        dispatch(helper, "join Ember Unknown");
        assertFalse(member(helper).hasFaction());
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.roster", true);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "roster add Bob");
        List<FPlayer> joining = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void checkPlayer(FPlayerJoinEvent event) {
                joining.add(event.getfPlayer());
            }
        }, plugin);
        dispatch(helper, "join Ember Bob");
        assertEquals(List.of(member(guest)), joining);
        assertEquals(faction, member(guest).getFaction(), () -> messages(helper));
        assertFalse(member(helper).hasFaction());
    }

    @Test
    void theOnlineInvitationUsesTheAltCommandEvenWithoutRegularJoinAccess() {
        guest.addAttachment(plugin, Permission.JOIN.node, false);
        List<String> invitations = new ArrayList<>();
        BukkitMessageDispatcher messages = new BukkitMessageDispatcher(plugin.getTaskScheduler());
        MessageDispatcher.install(new MessageDispatcher.Provider() {
            @Override
            public String plain(String text, Refactor... replacements) {
                return messages.plain(text, replacements);
            }

            @Override
            public void send(CommandSender sender, String text, Refactor... replacements) {
                messages.send(sender, text, replacements);
            }

            @Override
            public void send(CommandSender sender, AtlasMessage message) {
                if (sender == guest) invitations.add(message.toJSONString());
            }
        });
        try {
            dispatch(leader, "alt invite Bob");
        } finally {
            MessageDispatcher.install(messages);
        }
        assertEquals(1, invitations.size());
        assertTrue(invitations.get(0).contains("/f alt join Ember"));
        assertFalse(invitations.get(0).contains("/f join Ember"));
        dispatch(guest, "alt join Ember");
        assertTrue(member(guest).isAlt());
        assertFalse(faction.getRoster().containsKey(member(guest).getId()));
    }

    @Test
    void anAltInvitationCannotSkipTheRosterWithoutAltAccess() {
        dispatch(leader, "alt invite Bob");
        guest.addAttachment(plugin, Permission.ALTS.node, false);
        dispatch(guest, "join Ember");
        assertFalse(member(guest).hasFaction());
        assertTrue(faction.altInvited(member(guest)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"roster-off", "grace", "rostered"})
    void acceptingAnAltInviteAlwaysRequiresAltAccess(String mode) {
        if ("rostered".equals(mode)) {
            dispatch(leader, "roster add Bob");
            assertTrue(faction.getRoster().containsKey(member(guest).getId()));
        } else {
            boolean grace = "grace".equals(mode);
            ConfigurationTestFiles.set(plugin, "factions.yml",
                    grace ? "faction-settings.toggles.grace" : "commands.roster", grace);
            AtlasConfig.getInstance().reload();
        }
        dispatch(leader, "alt invite Bob");
        guest.addAttachment(plugin, Permission.ALTS.node, false);
        dispatch(guest, "alt join Ember");
        assertFalse(member(guest).hasFaction());
        dispatch(guest, "join Ember");
        assertFalse(member(guest).hasFaction());
        assertTrue(faction.altInvited(member(guest)));
        assertTrue(faction.getAltPlayers().isEmpty());
    }

    @Test
    void losingAltPermissionDuringRegularJoinPreservesTheInvitation() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.roster", false);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "alt invite Bob");
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onJoin(FPlayerJoinEvent event) {
                guest.addAttachment(plugin, Permission.ALTS.node, false);
            }
        }, plugin);
        dispatch(guest, "join Ember");
        assertFalse(member(guest).hasFaction());
        assertTrue(faction.altInvited(member(guest)));
    }

    @Test
    void anAltInvitationRevokedDuringAdmissionIsNotConsumed() {
        dispatch(leader, "alt invite Bob");
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onJoin(FPlayerJoinEvent event) {
                faction.deinvite(member(guest));
            }
        }, plugin);
        dispatch(guest, "alt join Ember");
        assertFalse(member(guest).hasFaction());
        assertFalse(faction.altInvited(member(guest)));
    }

    @Test
    void acceptingAnAltInvitationThroughJoinDoesNotRequireARegularRosterSlot() {
        dispatch(leader, "alt invite Bob");
        assertTrue(faction.altInvited(member(guest)));
        assertFalse(faction.getRoster().containsKey(member(guest).getId()));
        dispatch(guest, "join Ember");
        assertTrue(member(guest).isAlt(), () -> messages(guest));
        assertTrue(faction.getAltPlayers().contains(member(guest)));
        assertFalse(faction.getRoster().containsKey(member(guest).getId()));
    }

    @Test
    void disablingAltsSuspendsPendingInvitationsEvenThroughRegularJoin() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.roster", false);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "alt invite Bob");
        assertTrue(faction.altInvited(member(guest)));
        Conf.factionMemberLimit = 1;
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.alt", false);
        AtlasConfig.getInstance().reload();
        dispatch(guest, "join Ember");
        assertFalse(member(guest).hasFaction());
        assertTrue(faction.altInvited(member(guest)));
        assertTrue(faction.getAltPlayers().isEmpty());

        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.alt", true);
        AtlasConfig.getInstance().reload();
        dispatch(guest, "join Ember");
        assertTrue(faction.getAltPlayers().contains(member(guest)));
        assertFalse(faction.altInvited(member(guest)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"join Ember", "alt join Ember"})
    void disablingAltsDuringAJoinEventStopsAdmission(String command) {
        dispatch(leader, "roster add Bob");
        dispatch(leader, "alt invite Bob");
        assertTrue(faction.altInvited(member(guest)));
        List<FPlayer> attempts = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void disableAlts(FPlayerJoinEvent event) {
                attempts.add(event.getfPlayer());
                ConfigurationTestFiles.set(plugin, "factions.yml", "commands.alt", false);
                AtlasConfig.getInstance().reload();
            }
        }, plugin);
        dispatch(guest, command);
        assertEquals(List.of(member(guest)), attempts);
        assertFalse(member(guest).hasFaction());
        assertTrue(faction.altInvited(member(guest)));
    }

    @Test
    void delegatedJoinUsesTheTargetsAltSlotsWithoutDisplacingRegularMembers() {
        PlayerMock helper = player("Casey", Permission.JOIN, Permission.JOIN_OTHERS);
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.roster", false);
        AtlasConfig.getInstance().reload();
        int slots = faction.getUpgrade(UpgradeType.ALTS).getExpansion();
        assertTrue(slots > 0);
        for (int i = 0; i < slots; i++) {
            member(player("Alt" + i)).setFaction(faction, true);
        }
        dispatch(leader, "alt invite Bob");
        assertTrue(faction.altInvited(member(guest)));
        dispatch(helper, "join Ember Bob");
        assertFalse(member(guest).hasFaction());
        assertEquals(slots, faction.getAltPlayers().size());

        dispatch(leader, "alt revoke Bob");
        dispatch(leader, "invite Bob");
        dispatch(helper, "join Ember Bob");
        assertTrue(faction.getFPlayers().contains(member(guest)));
        assertTrue(guest.disconnect());
        Conf.factionMemberLimit = 2;
        dispatch(leader, "alt kick Alt0");
        PlayerMock alt = player("River");
        dispatch(leader, "alt invite River");
        dispatch(helper, "join Ember River");
        assertTrue(faction.getAltPlayers().contains(member(alt)));
        assertTrue(faction.getFPlayers().contains(member(guest)));
    }

    @Test
    void creationAlsoHonorsAndConsumesReservationsForTheNamedPlayer() {
        leader.addAttachment(plugin, Permission.RESERVE.node, true);
        dispatch(leader, "reserve Frost bob");
        PlayerMock other = player("Casey", Permission.CREATE);
        dispatch(other, "create FROST");
        assertFalse(member(other).hasFaction());
        assertTrue(FactionData.getInstance().isTagReversed("Frost"));
        create(guest, "Frost");
        assertFalse(FactionData.getInstance().isTagReversed("Frost"));
    }

    @Test
    void aReservedNameCannotBeTakenByRenamingEvenWhenNewReservationsAreDisabled() {
        leader.addAttachment(plugin, Permission.RESERVE.node, true);
        dispatch(leader, "reserve Frost Bob");
        assertTrue(FactionData.getInstance().isTagReversed("Frost"));
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.reserve", false);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "rename fRoSt");
        assertEquals("Ember", faction.getTag());
        assertTrue(FactionData.getInstance().isTagReversed("Frost"));

        Faction other = create(guest, "Sky");
        Listener cancel = new Listener() {
            @EventHandler
            public void cancelRename(FactionRenameEvent event) {
                event.setCancelled(true);
            }
        };
        server.getPluginManager().registerEvents(cancel, plugin);
        dispatch(guest, "tag Frost");
        assertEquals("Sky", other.getTag());
        assertTrue(FactionData.getInstance().isTagReversed("Frost"));
        HandlerList.unregisterAll(cancel);
        dispatch(guest, "tag FROST");
        assertEquals("FROST", other.getTag());
        assertFalse(FactionData.getInstance().isTagReversed("Frost"));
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
