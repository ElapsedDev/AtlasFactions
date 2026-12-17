package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.menu.menus.RaidClaimPanelMenu;
import com.massivecraft.factions.objects.BlockCoordinates;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameplayTimeTest extends GameplayTest {

    @Test
    void scheduledRaidControlEndsBothSidesExactlyAtExpiry() {
        Faction attacker = Factions.getInstance().createFaction();
        Faction defender = Factions.getInstance().createFaction();
        defender.startRaidTimer(attacker);
        long start = defender.getRaidTimer();
        advance(Duration.ofMinutes(30).minusSeconds(2));
        ticks(20);
        assertTrue(defender.isRaidTimerActive());
        assertEquals("1", defender.getPhase().getName());
        ticks(20);
        assertFalse(defender.isRaidTimerActive());
        assertFalse(attacker.isCurrentlyRaiding());
        assertEquals(start + Duration.ofMinutes(30).toMillis(), defender.getPreviousRaid());
    }

    @Test
    void scheduledCleanupOnlyReleasesExpiredRaidClaims() {
        PlayerMock leader = player("Leader", Permission.CREATE);
        Faction faction = create(leader, "Ember");
        Board board = Board.getInstance();
        FLocation permanent = new FLocation(leader).getRelative(12, 0);
        board.setFactionAt(faction, permanent);
        MenuSettings menu = AtlasConfig.getInstance().getMenu();
        assertTrue(new RaidClaimPanelMenu(leader).execute(menu.getRaidClaimPurchaseSlot(), null));
        ticks(20);
        assertEquals(2, board.getRaidClaims(faction).size());
        advance(Duration.ofSeconds(menu.getRaidClaimDurationSeconds() - 3));
        ticks(20);
        assertEquals(2, board.getRaidClaims(faction).size());
        ticks(20);
        assertTrue(board.getRaidClaims(faction).isEmpty());
        assertEquals(1, board.getAllClaims(faction).size());
        assertEquals(faction, board.getFactionAt(permanent));
    }

    @Test
    void shieldWaitsForPendingTimeThenFollowsLocalHours() {
        Faction faction = Factions.getInstance().createFaction();
        long pending = AtlasConfig.getInstance().getMenu().getShieldPendingTime();
        long now = GameTime.millis();
        int start = Instant.ofEpochMilli(now + pending).atZone(ZoneId.systemDefault()).getHour();
        faction.setPendingShieldStart(start);
        faction.setPendingShieldEnd((start + 1) % 24);
        faction.setShieldCreation(now);
        advance(Duration.ofMillis(pending).minusSeconds(2));
        ticks(20);
        assertTrue(faction.isShieldPending());
        assertFalse(faction.isShieldActive());
        ticks(20);
        assertFalse(faction.isShieldPending());
        assertTrue(faction.isShieldActive());
        advance(Duration.ofHours(1).minusSeconds(1));
        ticks(20);
        assertFalse(faction.isShieldActive());
    }

    @Test
    void loginProtectionEndsAfterTheConfiguredWindow() {
        FPlayer player = member(player("Alice"));
        assertTrue(player.hasLoginPvpDisabled());
        advance(Duration.ofSeconds(Conf.noPVPDamageToOthersForXSecondsAfterLogin));
        assertTrue(player.hasLoginPvpDisabled());
        advance(Duration.ofMillis(1));
        assertFalse(player.hasLoginPvpDisabled());
    }

    @Test
    void deathFreezesRegenerationAndRecoveredPowerIsCapped() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.powerfreeze", 60);
        AtlasConfig.getInstance().reload();
        PlayerMock player = player("Leader", Permission.CREATE);
        Faction faction = create(player, "Ember");
        FPlayer leader = member(player);
        double start = leader.getPower();
        leader.onDeath();
        advance(Duration.ofSeconds(59));
        assertTrue(faction.isPowerFrozen());
        assertEquals(start - Conf.powerPerDeath, leader.getPower(), 0.0001);
        advance(Duration.ofSeconds(1));
        assertFalse(faction.isPowerFrozen());
        double resumed = leader.getPower();
        advance(Duration.ofMinutes(1));
        assertEquals(resumed + Conf.powerPerMinute, leader.getPower(), 0.0001);
        advance(Duration.ofDays(1));
        assertEquals(leader.getPowerMax(), leader.getPower());
    }

    @Test
    void spawnerValueMaturesWithoutChangingPotentialOrExceedingItsPrice() {
        FactionValue value = new FactionValue(Factions.getInstance().createFaction());
        BlockCoordinates spot = new BlockCoordinates(1, 64, 2, "world");
        value.addSpawnerValue(spot, EntityType.ZOMBIE, 2);
        Duration maturation = Duration.ofMillis(AtlasConfig.getInstance().getFactionTop().getTimeElapsedMillis());
        assertEquals(1_000_000L, value.calculatePotential());
        assertEquals(0L, value.calculate());
        advance(maturation.dividedBy(2));
        assertEquals(500_000L, value.calculate());
        assertEquals(500_000D, value.getSpawnerValue(EntityType.ZOMBIE, false));
        assertEquals(1_000_000L, value.calculatePotential());
        assertFalse(value.getSpawnerValue(spot).isMax());
        advance(maturation.dividedBy(2));
        assertEquals(1_000_000L, value.calculate());
        assertTrue(value.getSpawnerValue(spot).isMax());
        advance(maturation);
        assertEquals(1_000_000L, value.calculate());
    }
}
