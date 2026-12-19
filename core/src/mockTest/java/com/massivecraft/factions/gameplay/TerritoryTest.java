package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.databases.Cache;
import com.massivecraft.factions.event.LandClaimEvent;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.tasks.MessageReminders;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TerritoryTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;
    private Board board;
    private FLocation chunk;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE, Permission.SETWARP, Permission.CLAIM_RADIUS,
                Permission.OWNERLIST, Permission.STUCK, Permission.WILD_TELEPORT, Permission.FLY_FLY);
        faction = create(leader, "Ember");
        board = Board.getInstance();
        chunk = new FLocation(leader);
    }

    @Test
    void removingTheLastNamedOwnerReleasesTheClaimForUnclaiming() {
        PlayerMock bob = player("Bob");
        member(bob).setFaction(faction, false);
        dispatch(leader, "claim");
        dispatch(leader, "owner Alice");
        dispatch(leader, "owner Bob");
        dispatch(leader, "owner Alice");
        assertTrue(faction.isPlayerInOwnerList(member(bob), chunk));
        dispatch(leader, "unclaim");
        assertEquals(faction, board.getFactionAt(chunk), "Bob still owns this claim");
        dispatch(leader, "owner Bob");
        assertFalse(faction.doesLocationHaveOwnersSet(chunk));
        dispatch(leader, "unclaim");
        assertTrue(board.getFactionAt(chunk).isWilderness(), () -> messages(leader));
    }

    @Test
    void emptyLegacyOwnershipEntriesDoNotRestrictClaimOrUnclaim() {
        faction.getClaimOwnership().put(chunk, new HashSet<>());
        dispatch(leader, "claim");
        assertEquals(faction, board.getFactionAt(chunk), () -> messages(leader));
        faction.getClaimOwnership().put(chunk, new HashSet<>());
        dispatch(leader, "unclaim");
        assertTrue(board.getFactionAt(chunk).isWilderness(), () -> messages(leader));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void misspelledOwnerNeverDefaultsToTheSender(boolean atLimit) {
        int original = Conf.ownedAreasLimitPerFaction;
        try {
            Conf.ownedAreasLimitPerFaction = 1;
            dispatch(leader, "claim");
            if (atLimit) dispatch(leader, "owner");
            assertEquals(atLimit, faction.isPlayerInOwnerList(member(leader), chunk));
            messages(leader);
            dispatch(leader, "owner Missing");
            assertEquals(atLimit, faction.isPlayerInOwnerList(member(leader), chunk));
            assertTrue(messages(leader).contains("Missing"));
        } finally {
            Conf.ownedAreasLimitPerFaction = original;
        }
    }

    @Test
    void atTheOwnershipLimitAnExistingOwnerCanStillBeRemoved() {
        int original = Conf.ownedAreasLimitPerFaction;
        try {
            Conf.ownedAreasLimitPerFaction = 1;
            dispatch(leader, "claimline 2 east");
            assertEquals(faction, board.getFactionAt(chunk.getRelative(1, 0)));
            dispatch(leader, "owner Alice");
            assertTrue(faction.isPlayerInOwnerList(member(leader), chunk));
            PlayerMock bob = player("Bob");
            member(bob).setFaction(faction, false);
            dispatch(leader, "owner Bob");
            assertTrue(faction.isPlayerInOwnerList(member(bob), chunk));
            dispatch(leader, "owner Bob");
            assertFalse(faction.isPlayerInOwnerList(member(bob), chunk));
            Location first = leader.getLocation();
            leader.teleport(first.clone().add(16, 0, 0));
            dispatch(leader, "owner Alice");
            assertFalse(faction.doesLocationHaveOwnersSet(new FLocation(leader)));
            assertTrue(messages(leader).contains("owned areas per faction"));
            leader.teleport(first);
            dispatch(leader, "owner Alice");
            assertFalse(faction.getClaimOwnership().containsKey(chunk));
            assertEquals(0, faction.getCountOfClaimsWithOwners());
            leader.teleport(first.clone().add(16, 0, 0));
            dispatch(leader, "owner Alice");
            assertTrue(faction.isPlayerInOwnerList(member(leader), chunk.getRelative(1, 0)));
        } finally {
            Conf.ownedAreasLimitPerFaction = original;
        }
    }

    @Test
    void claimsAndOwnershipFollowTheCurrentChunk() {
        dispatch(leader, "claim");
        assertEquals(faction, board.getFactionAt(chunk), () -> messages(leader));
        dispatch(leader, "owner Alice");
        assertTrue(faction.isPlayerInOwnerList(member(leader), chunk), () -> messages(leader));
        messages(leader);
        dispatch(leader, "ownerlist");
        assertTrue(messages(leader).contains("Alice"));
        dispatch(leader, "owner");
        assertFalse(faction.doesLocationHaveOwnersSet(chunk));
        dispatch(leader, "claimat " + chunk.getWorldName() + " " + (chunk.getX() + 1) + " " + chunk.getZ());
        assertEquals(faction, board.getFactionAt(chunk.getRelative(1, 0)), () -> messages(leader));
        dispatch(leader, "claimat " + chunk.getWorldName() + " 90000 90000");
        assertEquals(2, board.getAllClaims(faction).size());
        dispatch(leader, "unclaim");
        assertTrue(board.getFactionAt(chunk).isWilderness());
        assertEquals(1, board.getAllClaims(faction).size());
    }

    @Test
    void lineClaimsAndBaseRegionExcludeUnclaimedChunks() {
        dispatch(leader, "claimline 3 sideways");
        assertTrue(board.getAllClaims(faction).isEmpty());
        dispatch(leader, "cl 3 east");
        assertEquals(3, board.getAllClaims(faction).size(), () -> messages(leader));
        assertEquals(faction, board.getFactionAt(chunk.getRelative(2, 0)));
        dispatch(leader, "setbaseregion 2");
        ticks(5);
        assertTrue(faction.getBaseRegion().isInside(chunk));
        assertTrue(faction.getBaseRegion().isInside(chunk.getRelative(1, 0)));
        assertFalse(faction.getBaseRegion().isInside(chunk.getRelative(0, 1)));
        dispatch(leader, "unclaimall");
        assertEquals(3, board.getAllClaims(faction).size(), "Opening confirmation must preserve the claims");
        assertTrue(Menu.getMenu(leader).execute(0, null));
        assertTrue(board.getAllClaims(faction).isEmpty());
    }

    @Test
    void staleSelectionsDoNotReactivateWhenLandIsReclaimedAfterRestart() {
        FLocation lost = chunk.getRelative(1, 0);
        FLocation transferred = chunk.getRelative(2, 0);
        FLocation otherWorld = new FLocation("other", (int) lost.getX(), (int) lost.getZ());
        Faction rival = Factions.getInstance().createFaction();
        dispatch(leader, "cl 3 east");
        dispatch(leader, "setbaseregion 3");
        ticks(5);
        assertTrue(faction.isInsideBaseRegion(lost));
        assertTrue(faction.isInsideBaseRegion(transferred));
        board.setFactionAt(faction, otherWorld);
        faction.getBaseRegion().addClaim(otherWorld);

        // The board was saved after the last faction snapshot.
        Factions.getInstance().save();
        board.removeAt(lost);
        board.setFactionAt(rival, transferred);
        reloadTerritory();

        assertEquals(rival.getId(), board.getIdAt(transferred));
        assertTrue(faction.isInsideBaseRegion(chunk));
        assertTrue(faction.isInsideBaseRegion(otherWorld));
        board.setFactionAt(faction, lost);
        board.setFactionAt(faction, transferred);
        assertFalse(faction.isInsideBaseRegion(lost));
        assertFalse(faction.isInsideBaseRegion(transferred));

        // Flush the ordered writer without taking a new faction snapshot.
        board.save(true);
        Faction saved = plugin.getBackend().createFactionsStore().load().get(faction.getId());
        assertFalse(saved.isInsideBaseRegion(lost));
        assertFalse(saved.isInsideBaseRegion(transferred));
        assertTrue(saved.isInsideBaseRegion(otherWorld));

        dispatch(leader, "setbaseregion 3");
        ticks(5);
        assertTrue(faction.isInsideBaseRegion(lost));
        assertTrue(faction.isInsideBaseRegion(transferred));
    }

    @Test
    void losingTheLastSelectedChunkResumesRemindersAcrossRestart() {
        dispatch(leader, "claim");
        dispatch(leader, "setbaseregion 1");
        ticks(5);
        assertTrue(faction.isInsideBaseRegion(chunk));
        dispatch(leader, "unclaim");
        assertTrue(faction.getBaseRegion().isEmpty());
        Factions.getInstance().save();
        reloadTerritory();

        messages(leader);
        new MessageReminders().run();
        ticks(2);
        assertTrue(messages(leader).contains("/f setbaseregion"));

        dispatch(leader, "claim");
        dispatch(leader, "setbaseregion 1");
        ticks(5);
        assertTrue(faction.isInsideBaseRegion(chunk));
        messages(leader);
        new MessageReminders().run();
        ticks(2);
        assertFalse(messages(leader).contains("/f setbaseregion"));
    }

    private void reloadTerritory() {
        board.save(true);
        Factions.getInstance().load();
        assertTrue(board.load());
        plugin.runStorageChecks();
        faction = member(leader).getFaction();
    }

    @Test
    void protectionVetoAlsoAppliesToAutomaticClaims() {
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void veto(LandClaimEvent event) {
                event.setCancelled(true);
            }
        }, plugin);
        dispatch(leader, "autoclaim");
        assertEquals(faction, member(leader).getAutoClaimFor());
        assertTrue(board.getFactionAt(chunk).isWilderness());
        dispatch(leader, "autoclaim");
        assertNull(member(leader).getAutoClaimFor());
        dispatch(leader, "claim");
        assertTrue(board.getAllClaims(faction).isEmpty());
    }

    @Test
    void homeTeleportRunsOnlyAfterTheWarmup() {
        dispatch(leader, "claim");
        dispatch(leader, "sethome");
        assertTrue(faction.hasHome(), () -> messages(leader));
        Location away = leader.getLocation().add(48, 0, 0);
        leader.teleport(away);
        dispatch(leader, "home");
        assertTrue(member(leader).isWarmingUp(), () -> messages(leader));
        ticks((int) AtlasConfig.getInstance().getFaction().getFactionHomeWarmup() * 20 - 1);
        assertEquals(away, leader.getLocation());
        ticks(1);
        assertEquals(faction.getHome(), leader.getLocation());
        assertFalse(member(leader).isWarmingUp());
    }

    @Test
    void damageCancelsPendingTeleportsAndDuplicateStuckRequestsKeepTheirDeadline() {
        dispatch(leader, "claim");
        dispatch(leader, "sethome");
        Location away = leader.getLocation().add(48, 0, 0);
        leader.teleport(away);
        member(leader).setLastStoodAt(new FLocation(leader));
        dispatch(leader, "home");
        dispatch(leader, "stuck");
        Cache cache = Cache.getInstance();
        long expiry = cache.getFactionStuckExpiration(leader.getUniqueId());
        ticks(2);
        dispatch(leader, "stuck");
        assertEquals(expiry, cache.getFactionStuckExpiration(leader.getUniqueId()).longValue());
        assertTrue(member(leader).isWarmingUp());
        server.getPluginManager().callEvent(new EntityDamageEvent(leader, EntityDamageEvent.DamageCause.FALL, 1));
        assertFalse(cache.hasFactionStuck(leader.getUniqueId()));
        assertFalse(member(leader).isWarmingUp());
        ticks((int) AtlasConfig.getInstance().getFaction().getStuckDelay() * 20);
        assertEquals(away, leader.getLocation());
    }

    @Test
    void wildernessTeleportLandsAtTheCenterOfAnUnclaimedChunk() {
        leader.getWorld().getWorldBorder().setSize(128);
        dispatch(leader, "wild");
        Location destination = leader.getLocation();
        assertTrue(board.getFactionAt(new FLocation(destination)).isWilderness());
        assertEquals(7, destination.getBlockX() & 15);
        assertEquals(7, destination.getBlockZ() & 15);
    }

    @Test
    void factionFlightTogglesInOwnLandAfterWarmup() {
        dispatch(leader, "claim");
        dispatch(leader, "fly");
        ticks((int) AtlasConfig.getInstance().getFly().getWarmup() * 20 + 1);
        assertTrue(member(leader).isFlying(), () -> messages(leader));
        dispatch(leader, "fly");
        assertFalse(member(leader).isFlying());
    }

    @Test
    void passwordProtectedWarpRequiresOwnedLandAndTheCorrectPassword() {
        dispatch(leader, "setwarp base coral");
        assertFalse(faction.isWarp("base"));
        dispatch(leader, "claim");
        dispatch(leader, "setwarp base coral");
        assertTrue(faction.isWarp("base"), () -> messages(leader));
        Location destination = leader.getLocation();
        leader.teleport(destination.clone().add(64, 0, 0));
        dispatch(leader, "warp base wrong");
        assertFalse(member(leader).isWarmingUp());
        dispatch(leader, "warp base coral");
        assertTrue(member(leader).isWarmingUp());
        ticks((int) AtlasConfig.getInstance().getFaction().getFactionWarpWarmup() * 20);
        assertEquals(destination, leader.getLocation());
        dispatch(leader, "delwarp base");
        assertFalse(faction.isWarp("base"));
    }
}
