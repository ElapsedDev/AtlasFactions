package com.massivecraft.factions;

import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.event.FactionDisbandEvent;
import com.massivecraft.factions.listeners.FactionsExplosionListener;
import com.massivecraft.factions.menu.menus.RaidControlMenu;
import com.massivecraft.factions.modules.activity.ActivityPeriod;
import com.massivecraft.factions.modules.activity.MemberActivity;
import com.massivecraft.factions.modules.coordination.Alert;
import com.massivecraft.factions.modules.coordination.Coordination;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionRaidAction;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.structure.RaidTimer;
import com.massivecraft.factions.tasks.RaidTimerControl;
import com.massivecraft.factions.tasks.RaidTimerReminder;
import org.bukkit.ExplosionResult;
import org.bukkit.Location;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.TNTPrimedMock;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RaidGameplayMockTest extends GameplayTest {

    private Faction defender;
    private Faction attacker;

    @BeforeEach
    void setUp() {
        defender = Factions.getInstance().createFaction();
        attacker = Factions.getInstance().createFaction();
        defender.setTag("River");
        attacker.setTag("Sky");
    }

    @Test
    void optionalRaidAlertRequiresAnAcceptedOpeningAndNeverRepeatsOnRefresh() {
        PlayerMock officer = player("Officer");
        member(officer).setFaction(attacker, false);
        Location base = officer.getLocation();
        Board.getInstance().setFactionAt(defender, new FLocation(base));
        defender.setBaseRegion(new Region());
        defender.getBaseRegion().addClaim(new FLocation(base));
        Coordination state = ((MemoryFaction) defender).getCoordination();
        hit(officer, base, false);
        assertTrue(defender.isRaidTimerActive());
        assertTrue(state.history(1).isEmpty());
        defender.endRaidTimer();
        advance(Duration.ofMillis(AtlasConfig.getInstance().getRaid().getCooldown() + 1));
        ConfigurationTestFiles.set(plugin, "factions.yml", "coordination.raid-start-alerts", true);
        AtlasConfig.getInstance().reload();
        hit(officer, base, true);
        assertTrue(state.history(1).isEmpty());
        hit(officer, base, false);
        advance(Duration.ofSeconds(1));
        hit(officer, base, false);
        assertEquals(1, state.history(10).size());
        assertEquals(Alert.Kind.RAID, state.history(1).get(0).getKind());
        assertTrue(((MemoryFaction) attacker).getCoordination().history(1).isEmpty());
    }

    @Test
    void competingOpeningsForTheSamePairAnnounceOnlyTheWinningStart() {
        PlayerMock officer = player("Officer");
        member(officer).setFaction(attacker, false);
        Location base = officer.getLocation();
        Board.getInstance().setFactionAt(defender, new FLocation(base));
        defender.setBaseRegion(new Region());
        defender.getBaseRegion().addClaim(new FLocation(base));
        ConfigurationTestFiles.set(plugin, "factions.yml", "coordination.raid-start-alerts", true);
        AtlasConfig.getInstance().reload();
        FactionValue value = new FactionValue(defender) {
            private boolean competing;

            @Override
            public long calculate() {
                // Let a second region finish between eligibility and the first timer commit.
                if (!competing) {
                    competing = true;
                    hit(officer, base, false);
                }
                return 500;
            }
        };
        value.setLastCheckTimeStamp(GameTime.millis());
        ValueData.put(defender.getId(), value);
        hit(officer, base, false);
        assertEquals(defender, attacker.getRaiding());
        assertEquals(1, ((MemoryFaction) defender).getCoordination().history(10).size());
        assertEquals(2, raidHits(officer));
    }

    @Test
    void simultaneousStartsCannotAssignTheSameAttackerTwice() throws Exception {
        Faction other = Factions.getInstance().createFaction();
        CompletableFuture<Void> calculating = new CompletableFuture<>();
        CompletableFuture<Void> resume = new CompletableFuture<>();
        FactionValue value = new FactionValue(defender) {
            @Override
            public long calculate() {
                calculating.complete(null);
                resume.join();
                return 500;
            }
        };
        value.setLastCheckTimeStamp(GameTime.millis());
        ValueData.put(defender.getId(), value);

        // Pause one region after eligibility but before it publishes its opening value.
        CompletableFuture<Void> starting = CompletableFuture.runAsync(() -> defender.startRaidTimer(attacker));
        try {
            calculating.get(5, TimeUnit.SECONDS);
            other.startRaidTimer(attacker);
        } finally {
            resume.complete(null);
            starting.get(5, TimeUnit.SECONDS);
        }

        assertTrue(other.isRaidTimerActive());
        assertEquals(other, attacker.getRaiding());
        assertFalse(defender.isRaidTimerActive());
        other.endRaidTimer();
        defender.startRaidTimer(attacker);
        assertEquals(defender, attacker.getRaiding());
        defender.endRaidTimer();
        assertEquals(500, history(defender).getOpeningValue());
    }

    @Test
    void phasesCoverEverySecondAndBothSidesOfEachBoundary() {
        RaidSettings settings = AtlasConfig.getInstance().getRaid();
        long start = 100L;
        long end = start + 30 * 60_000L;
        for (long remaining = 1; remaining < end - start; remaining += 1000) {
            RaidTimer timer = RaidTimer.at(settings, start, end - remaining).get();
            assertEquals(remaining, timer.getRemainingMillis());
            assertEquals(remaining <= 300_000 ? 5 : remaining <= 900_000 ? 15 : 30, timer.getPhaseKey());
        }
        for (int minutes : new int[] {5, 15, 30}) {
            assertEquals(minutes, RaidTimer.at(settings, start, end - minutes * 60_000L).get().getPhaseKey());
        }
        assertFalse(RaidTimer.at(settings, start, end).isPresent());
        assertFalse(RaidTimer.at(settings, start, end + 1).isPresent());
    }

    @Test
    void invalidPhasesEndActiveTimersAndCannotStartNewOnes() {
        defender.startRaidTimer(attacker);
        String phases = "raidtimer-settings.phases";
        ConfigurationTestFiles.set(plugin, "menus.yml", phases, Collections.singletonMap("0",
                Collections.singletonMap("phase-name", "Zero")));
        ConfigurationTestFiles.set(plugin, "menus.yml", phases + ".-1.phase-name", "Invalid");
        ConfigurationTestFiles.set(plugin, "menus.yml", phases + ".oops.phase-name", "Invalid");
        AtlasConfig.getInstance().reload();
        assertTrue(AtlasConfig.getInstance().getRaid().getPhases().isEmpty());
        new RaidTimerReminder().run();
        new RaidTimerControl().run();
        assertFalse(defender.isRaidTimerActive());
        defender.startRaidTimer(attacker);
        assertFalse(defender.isRaidTimerActive());
    }

    @Test
    void onlyAnAcceptedHitInsideTheBaseByTheCurrentAttackerRefreshesTheOpening() {
        PlayerMock player = server.addPlayer("Officer");
        FPlayers.getInstance().getByPlayer(player).setFaction(attacker, false);
        PlayerMock rival = server.addPlayer("Rival");
        FPlayers.getInstance().getByPlayer(rival).setFaction(Factions.getInstance().createFaction(), false);
        Location base = player.getLocation();
        Location outside = base.clone().add(32, 0, 0);
        Board.getInstance().setFactionAt(defender, new FLocation(base));
        Board.getInstance().setFactionAt(defender, new FLocation(outside));
        defender.setBaseRegion(new Region());
        defender.getBaseRegion().addClaim(new FLocation(base));
        FactionValue value = new FactionValue(defender);
        value.setLastCheckTimeStamp(GameTime.millis());
        value.mergeBlockValue("BEDROCK", 5);
        ValueData.put(defender.getId(), value);
        defender.startRaidTimer(attacker);
        advance(Duration.ofMinutes(27));
        long original = defender.getRaidTimer();
        value.mergeBlockValue("BEDROCK", 7);
        hit(player, outside, false);
        hit(player, base, true);
        hit(rival, base, false);
        assertEquals(original, defender.getRaidTimer());
        assertEquals(0, raidHits(player));
        assertEquals(0, raidHits(rival));
        hit(player, base, false);
        assertEquals(1, raidHits(player));
        assertTrue(defender.getRaidTimer() > original);
        defender.endRaidTimer();
        assertEquals(500, history(defender).getOpeningValue());
    }

    private int raidHits(PlayerMock player) {
        return MemberActivity.snapshot(member(player), ActivityPeriod.SEASON, GameTime.millis())
                .get("raid-hits").intValueExact();
    }

    private void hit(PlayerMock source, Location location, boolean cancelled) {
        FactionsExplosionListener listener = new FactionsExplosionListener();
        TNTPrimedMock tnt = new TNTPrimedMock(server, UUID.randomUUID()) {};
        tnt.setLocation(source.getLocation());
        tnt.setSource(source);
        listener.onTNTSpawn(new EntitySpawnEvent(tnt));
        EntityExplodeEvent event = new EntityExplodeEvent(tnt, location, Collections.emptyList(), 1F,
                ExplosionResult.DESTROY);
        listener.onRaidTimerExplode(event);
        if (cancelled) event.setCancelled(true);
        listener.onRaidTimerHit(event);
    }

    @Test
    void raidCooldownRejectsHitsThroughTheLastMillisecond() {
        PlayerMock officer = player("Officer");
        member(officer).setFaction(attacker, false);
        Location base = officer.getLocation();
        Board.getInstance().setFactionAt(defender, new FLocation(base));
        defender.setBaseRegion(new Region());
        defender.getBaseRegion().addClaim(new FLocation(base));
        defender.startRaidTimer(attacker);
        defender.endRaidTimer();
        advance(Duration.ofMillis(AtlasConfig.getInstance().getRaid().getCooldown()));
        hit(officer, base, false);
        assertFalse(defender.isRaidTimerActive());
        advance(Duration.ofMillis(1));
        hit(officer, base, false);
        assertTrue(defender.isRaidTimerActive());
        assertEquals(defender, attacker.getRaiding());
    }

    @Test
    void lateProtectionDenialCannotStartARaid() {
        PlayerMock player = server.addPlayer("Officer");
        FPlayers.getInstance().getByPlayer(player).setFaction(attacker, false);
        Location base = player.getLocation();
        Board.getInstance().setFactionAt(defender, new FLocation(base));
        defender.setBaseRegion(new Region());
        defender.getBaseRegion().addClaim(new FLocation(base));
        hit(player, base, true);
        assertFalse(defender.isRaidTimerActive());
        assertEquals(0, raidHits(player));
        hit(player, base, false);
        assertEquals(1, raidHits(player));
        assertTrue(defender.isRaidTimerActive());
        assertTrue(attacker.isCurrentlyRaiding());
    }

    @Test
    void onlyAnAcceptedDisbandEndsTheRaidAndKeepsTheSurvivingHistory() {
        defender.startRaidTimer(attacker);
        FactionDisbandEvent denied = new FactionDisbandEvent(null, defender.getId(),
                FactionDisbandEvent.PlayerDisbandReason.PLUGIN);
        denied.setCancelled(true);
        server.getPluginManager().callEvent(denied);
        assertTrue(defender.isRaidTimerActive());
        assertTrue(attacker.isCurrentlyRaiding());

        server.getPluginManager().callEvent(new FactionDisbandEvent(null, attacker.getId(),
                FactionDisbandEvent.PlayerDisbandReason.PLUGIN));
        assertFalse(defender.isRaidTimerActive());
        assertFalse(attacker.isCurrentlyRaiding());
        assertEquals(FactionRaidAction.UNAVAILABLE, history(defender).getOpeningValue());
        assertTrue(Records.getInstance().getRecords(attacker, FactionAction.RAID).isEmpty());
    }

    @Test
    void staleControlCannotActOnADisbandedAttacker() {
        defender.startRaidTimer(attacker);
        PlayerMock staff = server.addPlayer("Staff");
        staff.setOp(true);
        RaidControlMenu panel = new RaidControlMenu(staff);
        Factions.getInstance().removeFaction(attacker.getId());
        assertTrue(panel.execute(0, null));
        assertTrue(defender.isRaidTimerActive());
        new RaidTimerControl().run();
        assertFalse(defender.isRaidTimerActive());
    }

    @Test
    void finalPhaseSurvivesReminderRefreshAndConfigReload() {
        defender.startRaidTimer(attacker);
        advance(Duration.ofMinutes(27));
        new RaidTimerControl().run();
        assertEquals("1", defender.getPhase().getName());
        new RaidTimerReminder().run();
        new RaidControlMenu(server.addPlayer("Staff")).init();

        String key = "raidtimer-settings.phases.5.phase-name";
        ConfigurationTestFiles.set(plugin, "menus.yml", key, "Final");
        AtlasConfig.getInstance().reload();
        assertEquals("Final", defender.getPhase().getName());
        defender.resetRaidTimerStart();
        assertEquals("3", defender.getPhase().getName());
        advance(Duration.ofMinutes(30));
        new RaidTimerControl().run();
        assertFalse(defender.isRaidTimerActive());
        assertFalse(attacker.isCurrentlyRaiding());
    }

    @Test
    void aLateRefreshCannotRestartAnExpiredRaidBeforeTheNextTimerTick() {
        defender.startRaidTimer(attacker);
        advance(Duration.ofMinutes(31));
        defender.resetRaidTimerStart();
        new RaidTimerControl().run();
        assertFalse(defender.isRaidTimerActive());
        assertFalse(attacker.isCurrentlyRaiding());
        assertTrue(defender.getPreviousRaid() > 0L);
        assertEquals(history(defender).getTimestamp(), history(attacker).getTimestamp());
    }

    @Test
    void missingDefenderReleasesAttackerAndOldControlCannotEndAnotherRaid() {
        defender.startRaidTimer(attacker);
        PlayerMock staff = server.addPlayer("Staff");
        staff.setOp(true);
        RaidControlMenu panel = new RaidControlMenu(staff);
        Factions.getInstance().removeFaction(defender.getId());
        new RaidTimerReminder().run();
        new RaidTimerControl().run();
        assertFalse(attacker.isCurrentlyRaiding());

        Faction next = Factions.getInstance().createFaction();
        next.startRaidTimer(attacker);
        assertTrue(panel.execute(0, null));
        assertTrue(next.isRaidTimerActive());
    }

    @Test
    void bothHistoriesKeepTheSameOpeningValueOnceAcrossReload() {
        FactionValue value = new FactionValue(defender);
        value.mergeBlockValue("BEDROCK", 5);
        value.setLastCheckTimeStamp(GameTime.millis());
        ValueData.put(defender.getId(), value);
        long opening = value.calculate();
        assertTrue(opening > 0);
        defender.startRaidTimer(attacker);
        defender.endRaidTimer();
        defender.endRaidTimer();
        Records.getInstance().save(true);
        Records.getInstance().load();

        FactionRaidAction attack = history(attacker);
        FactionRaidAction defense = history(defender);
        assertEquals(opening, attack.getOpeningValue());
        assertEquals(attack.getOpeningValue(), defense.getOpeningValue());
        assertEquals(attack.getTimestamp(), defense.getTimestamp());
        assertTrue(attack.getItemLog().getItemMeta().getLore().toString().contains("Opening value"));
    }

    @Test
    void upgradingOldRaidLoreCorrectsOnlyTheBundledLine() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "log-settings.RAID.log-item.lore",
                Arrays.asList("Custom raid log", "&6&l* &eValue: &c-&2$&a<amount>"));
        AtlasConfig.getInstance().reload();
        defender.startRaidTimer(attacker);
        defender.endRaidTimer();
        String lore = history(defender).getItemLog().getItemMeta().getLore().toString();
        assertTrue(lore.contains("Custom raid log"));
        assertTrue(lore.contains("Opening value"));
        assertTrue(lore.contains("Unavailable"));
    }

    @Test
    void valuationReloadMakesANewRaidOpeningUnavailable() {
        FactionValue value = new FactionValue(defender);
        value.setLastCheckTimeStamp(GameTime.millis());
        value.mergeBlockValue("BEDROCK", 5);
        value.setLastCheckValue(value.calculate());
        ValueData.put(defender.getId(), value);
        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.ftop-value-inside-baseregion-only", false);
        AtlasConfig.getInstance().reload();
        defender.startRaidTimer(attacker);
        defender.endRaidTimer();
        assertEquals(FactionRaidAction.UNAVAILABLE, history(defender).getOpeningValue());
        assertEquals(500, value.getLastCheckValue());
    }

    @Test
    void incompleteValuationCannotBecomeALoss() {
        FactionValue value = new FactionValue(defender);
        value.setLastCheckTimeStamp(GameTime.millis());
        value.setScanIncomplete(true);
        ValueData.put(defender.getId(), value);
        defender.startRaidTimer(attacker);
        defender.endRaidTimer();
        assertEquals(FactionRaidAction.UNAVAILABLE, history(attacker).getOpeningValue());
        assertTrue(history(defender).getItemLog().getItemMeta().getLore().toString().contains("Unavailable"));
    }

    private FactionRaidAction history(Faction faction) {
        assertEquals(1, Records.getInstance().getRecords(faction, FactionAction.RAID).size());
        return (FactionRaidAction) Records.getInstance().getRecords(faction, FactionAction.RAID).get(0);
    }
}
