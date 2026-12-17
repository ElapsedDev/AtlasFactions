package com.massivecraft.factions;

import com.massivecraft.factions.commands.CommandContext;
import com.massivecraft.factions.commands.claim.CmdClaim;
import com.massivecraft.factions.commands.claim.CmdUnclaim;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.event.LandClaimEvent;
import com.massivecraft.factions.event.LandUnclaimAllEvent;
import com.massivecraft.factions.event.LandUnclaimEvent;
import com.massivecraft.factions.menu.menus.RaidClaimPanelMenu;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.persist.MemoryBoard;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.RaidClaim;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.tasks.PositionCheckUpdate;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompetitiveClaimsMockTest {

    private ServerMock server;
    private FactionsPlugin plugin;
    private Board board;
    private Faction attacker;
    private Faction defender;
    private PlayerMock player;
    private FPlayer officer;
    private FLocation target;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(FactionsPlugin.class);
        board = Board.getInstance();
        attacker = Factions.getInstance().createFaction();
        defender = Factions.getInstance().createFaction();
        attacker.setPermanentPower(8);
        defender.setPermanentPower(1);
        player = server.addPlayer("Leader");
        officer = FPlayers.getInstance().getByPlayer(player);
        officer.setFaction(attacker, false);
        officer.setRole(Role.LEADER);
        target = new FLocation(player);
        defender.setBaseRegion(new Region());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void twoOpenPanelsShareOneLiveChunkAllowance() {
        PlayerMock second = server.addPlayer("Coleader");
        FPlayer other = FPlayers.getInstance().getByPlayer(second);
        other.setFaction(attacker, false);
        other.setRole(Role.COLEADER);
        second.teleport(new Location(player.getWorld(), 640, 70, 640));
        RaidClaimPanelMenu firstPanel = new RaidClaimPanelMenu(player);
        RaidClaimPanelMenu secondPanel = new RaidClaimPanelMenu(second);
        assertTrue(firstPanel.execute(4, null));
        server.getScheduler().performTicks(5);
        assertEquals(2, board.getRaidClaims(attacker).size());
        assertTrue(secondPanel.execute(4, null));
        server.getScheduler().performTicks(5);
        assertEquals(2, board.getRaidClaims(attacker).size());
        assertEquals(board.getAllClaims(attacker), board.getRaidClaims(attacker));
    }

    @Test
    void allowanceIsRecheckedAfterAnotherClaimDuringTheProtectionEvent() {
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void consumeAllowance(LandClaimEvent event) {
                for (int offset = 1; offset <= 2; offset++) {
                    FLocation other = target.getRelative(offset, 0);
                    board.setFactionAt(attacker, other);
                    board.setRaidClaim(other, new RaidClaim(attacker.getId(), 1, Long.MAX_VALUE));
                }
            }
        }, plugin);
        new RaidClaimPanelMenu(player).execute(4, null);
        server.getScheduler().performTicks(5);
        assertEquals(2, board.getRaidClaims(attacker).size());
        assertEquals("0", board.getIdAt(target));
    }

    @Test
    void radiusOneClaimsExactlyTheDisplayedChunk() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "raidclaims-settings.radius", 1);
        AtlasConfig.getInstance().reload();
        new RaidClaimPanelMenu(player).execute(4, null);
        server.getScheduler().performTicks(5);
        assertEquals(1, board.getRaidClaims(attacker).size());
        assertTrue(board.isRaidClaim(target));
        assertEquals(attacker.getId(), board.getIdAt(target));
    }

    @Test
    void queuedSpiralRechecksMembershipBeforeTakingLand() {
        new RaidClaimPanelMenu(player).execute(4, null);
        officer.setFaction(defender, false);
        server.getScheduler().performTicks(5);
        assertTrue(board.getAllClaims(attacker).isEmpty());
        assertTrue(board.getAllClaims(defender).isEmpty());
    }

    @Test
    void existingPermanentLandCannotBeConvertedIntoATemporaryClaim() {
        board.setFactionAt(attacker, target);
        RaidClaimPanelMenu panel = new RaidClaimPanelMenu(player);
        panel.execute(4, null);
        server.getScheduler().performTicks(5);
        assertFalse(board.isRaidClaim(target));
        assertEquals(attacker.getId(), board.getIdAt(target));
        assertTrue(board.getRaidClaims(attacker).isEmpty());
    }

    @Test
    void eligibleEnemyBorderTransfersAndLeavesTheOldRegion() {
        defendBorder();
        assertTrue(officer.attemptClaim(attacker, target, false, false));
        assertEquals(attacker.getId(), board.getIdAt(target));
        assertFalse(defender.isInsideBaseRegion(target));
    }

    @Test
    void anotherTransferDuringTheEventConsumesTheOnlyOverclaim() {
        defendBorder();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void takeOtherChunk(LandClaimEvent event) {
                board.setFactionAt(attacker, target.getRelative(1, 0));
            }
        }, plugin);
        assertFalse(officer.attemptClaim(attacker, target, false, false));
        assertEquals(1, defender.getLandRounded());
        assertEquals(defender, board.getFactionAt(target));
        assertTrue(defender.isInsideBaseRegion(target));
    }

    @Test
    void revokedAutoClaimCannotTakeEnemyLand() {
        defendBorder();
        officer.setRole(Role.COLEADER);
        attacker.setPermission(Role.COLEADER, PermissableAction.CLAIM, Access.ALLOW);
        assertTrue(officer.canClaimForFaction(attacker));
        officer.setAutoClaimFor(attacker);
        attacker.setPermission(Role.COLEADER, PermissableAction.CLAIM, Access.DENY);
        assertFalse(officer.attemptClaim(officer.getAutoClaimFor(), target, true));
        Location from = player.getLocation().add(48, 0, 0);
        officer.setLastStoodAt(new FLocation(from));
        new PositionCheckUpdate().refreshPosition(player, from, player.getLocation());
        assertNull(officer.getAutoClaimFor());
        assertEquals(defender, board.getFactionAt(target));
    }

    @Test
    void radiusClaimStopsWhenPermissionIsRevokedBeforeTheFirstTick() {
        defendBorder();
        officer.setRole(Role.COLEADER);
        attacker.setPermission(Role.COLEADER, PermissableAction.CLAIM, Access.ALLOW);
        player.addAttachment(plugin, Permission.CLAIM_RADIUS.node, true);
        assertTrue(Permission.CLAIM_RADIUS.has(player));
        new CmdClaim().perform(new CommandContext(player, Collections.singletonList("2"), "claim"));
        attacker.setPermission(Role.COLEADER, PermissableAction.CLAIM, Access.DENY);
        server.getScheduler().performTicks(5);
        assertTrue(board.getAllClaims(attacker).isEmpty());
        assertEquals(defender, board.getFactionAt(target));
    }

    @Test
    void raidClaimsKeepTheirSeparatePermission() {
        officer.setRole(Role.COLEADER);
        attacker.setPermission(Role.COLEADER, PermissableAction.CLAIM, Access.DENY);
        attacker.setPermission(Role.COLEADER, PermissableAction.RAID_CLAIM, Access.ALLOW);
        new RaidClaimPanelMenu(player).execute(4, null);
        server.getScheduler().performTicks(5);
        assertTrue(board.isRaidClaim(target));
    }

    @Test
    void claimPermissionIsRecheckedAfterTheProtectionEvent() {
        officer.setRole(Role.COLEADER);
        attacker.setPermission(Role.COLEADER, PermissableAction.CLAIM, Access.ALLOW);
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void revoke(LandClaimEvent event) {
                attacker.setPermission(Role.COLEADER, PermissableAction.CLAIM, Access.DENY);
            }
        }, plugin);
        assertFalse(officer.attemptClaim(attacker, target, false, false));
        assertTrue(board.getFactionAt(target).isWilderness());
    }

    @Test
    void protectedFriendlyAndSufficientlyPoweredTerritoryCannotBeOverclaimed() {
        defendBorder();
        defender.setPermanentPower(2);
        assertFalse(canClaim());
        defender.setPermanentPower(1);
        for (Relation relation : new Relation[] {Relation.ALLY, Relation.TRUCE}) {
            attacker.setRelationWish(defender, relation);
            defender.setRelationWish(attacker, relation);
            assertFalse(canClaim());
        }
        attacker.setRelationWish(defender, Relation.ENEMY);
        board.setFactionAt(Factions.getInstance().getSafeZone(), target);
        assertFalse(canClaim());
        board.setFactionAt(Factions.getInstance().getWarZone(), target);
        assertFalse(canClaim());
    }

    @Test
    void overclaimRequiresBorderAndEnabledSetting() {
        defendBorder();
        board.setFactionAt(defender, target.getRelative(-1, 0));
        board.setFactionAt(defender, target.getRelative(0, 1));
        board.setFactionAt(defender, target.getRelative(0, -1));
        assertFalse(canClaim());
        board.removeAt(target.getRelative(0, -1));
        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.allow-overclaim", false);
        AtlasConfig.getInstance().reload();
        assertFalse(canClaim());
    }

    @Test
    void cancelledUnclaimsRetainBaseMembership() {
        defendBorder();
        officer.setFaction(defender, false);
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void cancel(LandUnclaimEvent event) {
                event.setCancelled(true);
            }
        }, plugin);
        new CmdUnclaim().perform(new CommandContext(player, Collections.emptyList(), "unclaim"));
        assertEquals(defender.getId(), board.getIdAt(target));
        assertTrue(defender.isInsideBaseRegion(target));

        LandUnclaimAllEvent all = new LandUnclaimAllEvent(defender, officer);
        all.setCancelled(true);
        server.getPluginManager().callEvent(all);
        assertTrue(defender.isInsideBaseRegion(target));
    }

    @Test
    void livePowerRemainingAllowanceAndExpiryAreRespected() {
        attacker.setPermanentPower(1);
        RaidClaimPanelMenu panel = new RaidClaimPanelMenu(player);
        panel.execute(4, null);
        server.getScheduler().performTicks(5);
        assertEquals(1, board.getRaidClaims(attacker).size());
        long expiry = board.getRaidClaim(target).getExpiresAt();
        attacker.setPermanentPower(8);
        player.teleport(new Location(player.getWorld(), 640, 70, 640));
        new RaidClaimPanelMenu(player).execute(4, null);
        server.getScheduler().performTicks(5);
        assertEquals(2, board.getRaidClaims(attacker).size());
        assertEquals(expiry, board.getRaidClaim(target).getExpiresAt());
        assertEquals(2, board.removeExpiredRaidClaims(Long.MAX_VALUE));
        assertTrue(board.getAllClaims(attacker).isEmpty());
    }

    @Test
    void queuedSpiralStopsOnPermissionLossOrConfigurationReload() {
        officer.setRole(Role.COLEADER);
        attacker.setPermission(Role.COLEADER, PermissableAction.RAID_CLAIM, Access.ALLOW);
        new RaidClaimPanelMenu(player).execute(4, null);
        attacker.setPermission(Role.COLEADER, PermissableAction.RAID_CLAIM, Access.DENY);
        server.getScheduler().performTicks(5);
        assertTrue(board.getAllClaims(attacker).isEmpty());
        officer.setRole(Role.LEADER);
        new RaidClaimPanelMenu(player).execute(4, null);
        AtlasConfig.getInstance().reload();
        server.getScheduler().performTicks(5);
        assertTrue(board.getAllClaims(attacker).isEmpty());
    }

    @Test
    void reloadedTemporaryLandExpiresAtItsOriginalDeadline() {
        defendBorder();
        board.setRaidClaim(target, new RaidClaim(defender.getId(), 100, 200));
        board.save(true);
        Board restored = new MemoryBoard(plugin.getBackend().createBoardStore());
        assertTrue(restored.load());
        assertEquals(0, restored.removeExpiredRaidClaims(199));
        assertEquals(1, restored.removeExpiredRaidClaims(200));
        assertFalse(defender.isInsideBaseRegion(target));
        assertFalse(restored.isRaidClaim(target));
        assertEquals("0", restored.getIdAt(target));
        restored.save(true);
        assertTrue(board.load());
        assertEquals("0", board.getIdAt(target));
        assertEquals(defender.getId(), board.getIdAt(target.getRelative(1, 0)));
    }

    @Test
    void expiryUnclaimAndUnclaimAllRemoveBaseMembership() {
        defendBorder();
        board.setRaidClaim(target, new RaidClaim(defender.getId(), 100, 200));
        assertEquals(1, board.removeExpiredRaidClaims(201));
        assertFalse(defender.isInsideBaseRegion(target));
        defendBorder();
        board.removeAt(target);
        assertFalse(defender.isInsideBaseRegion(target));
        defendBorder();
        board.unclaimAll(defender.getId());
        assertFalse(defender.isInsideBaseRegion(target));
    }

    private void defendBorder() {
        attacker.setRelationWish(defender, Relation.ENEMY);
        board.setFactionAt(defender, target);
        board.setFactionAt(defender, target.getRelative(1, 0));
        defender.getBaseRegion().addClaim(target);
    }

    private boolean canClaim() {
        return officer.canClaimForFactionAtLocation(attacker, target, false);
    }
}
