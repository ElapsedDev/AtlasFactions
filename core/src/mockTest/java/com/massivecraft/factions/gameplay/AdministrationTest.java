package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.elapsed.objects.RegionSelection;
import com.massivecraft.factions.listeners.FactionRegionListener;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.objects.ChunkCoordinates;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdministrationTest extends GameplayTest {

    private PlayerMock leader;
    private PlayerMock admin;
    private Faction faction;

    @BeforeEach
    void setUp() {
        admin = player("Staff");
        admin.setOp(true);
        leader = player("Alice", Permission.CREATE);
        faction = create(leader, "Ember");
    }

    @Test
    void reservedTagCanOnlyBeClaimedByItsNamedFounder() {
        PlayerMock guest = player("Bob", Permission.CREATE);
        dispatch(admin, "reserve North Bob");
        dispatch(admin, "create North");
        assertFalse(member(admin).hasFaction());
        create(guest, "North");
    }

    @Test
    void permanentFactionsRequireAnExplicitUnlockBeforeDisband() {
        dispatch(admin, "permanent Ember");
        assertTrue(faction.isPermanent());
        dispatch(leader, "disband");
        assertTrue(Factions.getInstance().isTagTaken("Ember"));
        dispatch(admin, "permanent Ember");
        assertFalse(faction.isPermanent());
        dispatch(leader, "disband");
        assertTrue(Menu.getMenu(leader).execute(0, null));
        assertFalse(Factions.getInstance().isTagTaken("Ember"));
        assertFalse(member(leader).hasFaction());
    }

    @Test
    void powerCommandsDistinguishPlayerBoostsFromFixedFactionPower() {
        double initial = member(leader).getPower();
        dispatch(admin, "pm Alice -12");
        assertEquals(initial - 12, member(leader).getPower(), 0.001);
        dispatch(admin, "powerboost player Alice 15");
        assertEquals(15, member(leader).getPowerBoost());
        dispatch(admin, "powerboost faction Ember 5");
        assertEquals(5, faction.getPowerBoost());
        dispatch(admin, "permanentpower Ember 90");
        assertEquals(90, faction.getPermanentPower().intValue());
        dispatch(admin, "powerboost player Alice reset");
        assertEquals(0, member(leader).getPowerBoost());
        assertEquals(5, faction.getPowerBoost());
    }

    @Test
    void configurationTogglesSurviveReloadAndCanBeRestored() {
        AtlasConfig config = AtlasConfig.getInstance();
        boolean grace = config.getFaction().isGrace();
        boolean sotw = config.getFaction().isSotw();
        boolean shield = config.getFaction().isShieldLock();
        boolean spawners = config.getFaction().isSpawnerLock();
        for (boolean changed : new boolean[] {true, false}) {
            dispatch(admin, "grace");
            dispatch(admin, "sotw");
            dispatch(admin, "lockshield");
            dispatch(admin, "lockspawners");
            dispatch(admin, "reload");
            assertEquals(changed != grace, config.getFaction().isGrace());
            assertEquals(changed != sotw, config.getFaction().isSotw());
            assertEquals(changed != shield, config.getFaction().isShieldLock());
            assertEquals(changed != spawners, config.getFaction().isSpawnerLock());
        }
        faction.setPendingShieldStart(5);
        faction.setPendingShieldEnd(12);
        dispatch(admin, "resetshield Ember");
        assertEquals(0, faction.getPendingShieldStart());
        assertEquals(0, faction.getPendingShieldEnd());
    }

    @Test
    void numericConfigRejectsInvalidInputWithoutReplacingThePreviousValue() {
        int original = Conf.lineClaimLimit;
        try {
            dispatch(admin, "config lineClaimLimit 17");
            assertEquals(17, Conf.lineClaimLimit);
            dispatch(admin, "config lineClaimLimit invalid");
            assertEquals(17, Conf.lineClaimLimit);
        } finally {
            Conf.lineClaimLimit = original;
        }
    }

    @Test
    void removingZoneClaimsLeavesOtherOwnersAlone() {
        Factions factions = Factions.getInstance();
        Board board = Board.getInstance();
        FLocation safe = new FLocation(leader);
        FLocation war = safe.getRelative(1, 0);
        FLocation home = safe.getRelative(2, 0);
        board.setFactionAt(factions.getSafeZone(), safe);
        board.setFactionAt(factions.getWarZone(), war);
        board.setFactionAt(faction, home);
        dispatch(admin, "safeunclaimall " + safe.getWorldName());
        assertTrue(board.getFactionAt(safe).isWilderness());
        assertTrue(board.getFactionAt(war).isWarZone());
        dispatch(admin, "warunclaimall");
        assertTrue(board.getFactionAt(war).isWilderness());
        assertEquals(faction, board.getFactionAt(home));
    }

    @Test
    void wandClaimsOnlyTheInclusiveSelection() {
        dispatch(admin, "bypass on");
        assertTrue(member(admin).isAdminBypassing());
        dispatch(admin, "wand give");
        assertTrue(admin.getInventory().contains(Material.GOLDEN_AXE));
        dispatch(admin, "wand claim Ember");
        assertTrue(faction.getAllClaims().isEmpty());
        String world = admin.getWorld().getName();
        RegionSelection selection = FactionRegionListener.getOrCreateSelection(admin.getUniqueId());
        selection.setCorner1(new ChunkCoordinates(3, 4, world));
        selection.setCorner2(new ChunkCoordinates(2, 5, world));
        dispatch(admin, "wand claim Ember");
        assertEquals(4, faction.getAllClaims().size());
        assertEquals(faction, Board.getInstance().getFactionAt(new FLocation(world, 2, 4)));
        dispatch(admin, "bypass off");
        assertFalse(member(admin).isAdminBypassing());
    }

    @Test
    void staffCanReadFactionContactAndReturnAMemberHome() {
        dispatch(leader, "setpaypal treasurer@example.invalid");
        assertEquals("treasurer@example.invalid", faction.getPaypal());
        dispatch(admin, "seepaypal Ember");
        assertTrue(messages(admin).contains("treasurer@example.invalid"));
        dispatch(leader, "claim");
        dispatch(leader, "sethome");
        leader.teleport(leader.getLocation().add(64, 0, 0));
        member(admin).setFaction(faction, false);
        dispatch(admin, "ahome Alice");
        assertEquals(faction.getHome(), leader.getLocation());
    }

    @Test
    void saveCommandWritesCurrentFactionAndClaimToTheJsonStores() {
        dispatch(leader, "claim");
        dispatch(leader, "desc First base");
        dispatch(admin, "saveall");
        // The backend serializes writes, so a synchronous player save also drains earlier queued saves.
        FPlayers.getInstance().save(true);
        Faction saved = plugin.getBackend().createFactionsStore().load().get(faction.getId());
        assertNotNull(saved);
        assertEquals("First base", saved.getDescription());
        assertTrue(plugin.getBackend().createBoardStore().load().getClaims()
                .get(leader.getWorld().getName()).containsValue(faction.getId()));
    }
}
