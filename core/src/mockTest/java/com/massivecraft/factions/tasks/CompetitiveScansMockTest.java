package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.ProgressionSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.elapsed.objects.Region;
import com.massivecraft.factions.integration.spawners.BukkitSpawnerHook;
import com.massivecraft.factions.integration.spawners.SpawnerTestHooks;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.structure.FactionValue;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.ChunkMock;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompetitiveScansMockTest {

    private ServerMock server;
    private Faction faction;
    private FLocation missing;
    private FactionValue previous;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        MockBukkit.load(FactionsPlugin.class);
        faction = Factions.getInstance().createFaction();
        faction.setBaseRegion(new Region());
        missing = new FLocation("unavailable", 1, 2);
        faction.getBaseRegion().addClaim(missing);
        Board.getInstance().setFactionAt(faction, missing);
        previous = new FactionValue(faction);
        previous.mergeBlockValue("BEDROCK", 5);
        previous.setLastCheckTimeStamp(100);
        previous.setLastCheckValue(previous.calculate());
        ValueData.put(faction.getId(), previous);
    }

    @AfterEach
    void tearDown() {
        ValueData.remove(faction.getId());
        MockBukkit.unmock();
    }

    @Test
    void topMilestoneRequiresAContinuousLeadAndOnlyPaysOnce() {
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression.achievements.enabled", true);
        AtlasConfig.getInstance().reload();
        ProgressionSettings rules = AtlasConfig.getInstance().getFaction().getProgression();
        FactionTopUpdate.Lead lead = new FactionTopUpdate.Lead();
        long minute = 60000L;
        lead.observe(faction, rules, minute);
        lead.observe(faction, rules, 31 * minute);
        lead.observe(null, rules, 32 * minute);
        lead.observe(faction, rules, 33 * minute);
        lead.observe(faction, rules, 63 * minute);
        lead.observe(faction, rules, 123 * minute);
        lead.observe(faction, rules, 153 * minute);
        assertEquals(0, faction.getPoints());
        lead.observe(faction, rules, 183 * minute);
        assertEquals(25, faction.getPoints());
        lead.observe(faction, rules, 213 * minute);
        assertEquals(25, faction.getPoints());
    }

    @Test
    void missingWorldRetainsScoreAndTimestampAfterBoundedRetry() {
        new FactionValueCheck(faction);
        server.getScheduler().performTicks(25);
        assertSame(previous, ValueData.get(faction.getId()));
        assertEquals(500, previous.calculate());
        assertEquals(100, previous.getLastCheckTimeStamp());
        assertTrue(previous.isScanIncomplete());
        assertFalse(previous.isVerified());

        Board.getInstance().removeAt(missing);
        server.getScheduler().performTicks(15);
        assertSame(previous, ValueData.get(faction.getId()));
        new FactionValueCheck(faction);
        server.getScheduler().performTicks(6);
        assertNotSame(previous, ValueData.get(faction.getId()));
        assertTrue(ValueData.get(faction.getId()).isVerified());
        assertEquals(0, ValueData.get(faction.getId()).calculate());
    }

    @Test
    void snapshotFailureReleasesBothLeasesAndRetainsTheLastMeasurement() {
        World world = server.addSimpleWorld("unavailable");
        AtomicInteger releases = new AtomicInteger();
        Chunk unreadable = (Chunk) Proxy.newProxyInstance(Chunk.class.getClassLoader(),
                new Class<?>[]{Chunk.class}, (instance, method, args) -> {
                    if (method.getName().equals("getChunkSnapshot")) throw new IllegalStateException("read failed");
                    throw new AssertionError(method.getName());
                });
        new FactionValueCheck(faction, (requested, x, z, generate) -> {
            assertSame(world, requested);
            return CompletableFuture.completedFuture(new PlatformRuntime.ChunkLease(unreadable, releases::incrementAndGet));
        });
        server.getScheduler().performTicks(40);
        assertEquals(2, releases.get());
        assertSame(previous, ValueData.get(faction.getId()));
        assertEquals(500, previous.getLastCheckValue());
        assertTrue(previous.isScanIncomplete());
    }

    @Test
    void freshScanAfterReloadCountsOnlyTheSelectedBaseChunk() {
        Factions factions = Factions.getInstance();
        Board.getInstance().setFactionAt(faction, missing.getRelative(1, 0));
        factions.save();
        factions.load();
        Faction restored = factions.getFactionById(faction.getId());
        assertNotSame(faction, restored);

        Chunk chunk = zombieSpawnerChunk();
        List<FLocation> scanned = new ArrayList<>();
        runScan(restored, (world, x, z, generate) -> {
            scanned.add(new FLocation(world.getName(), x, z));
            return CompletableFuture.completedFuture(new PlatformRuntime.ChunkLease(chunk, () -> {}));
        });

        assertEquals(Collections.singletonList(missing), scanned);
        FactionValue measured = ValueData.get(restored.getId());
        assertNotSame(previous, measured);
        assertTrue(measured.isVerified());
        assertTrue(measured.getLastCheckValue() > 0);
        // The mock world also supplies a layer of valued bedrock beneath the spawner.
        assertEquals(measured.getBlockTotal() + 500_000, measured.calculatePotential());
    }

    private Chunk zombieSpawnerChunk() {
        World world = server.addSimpleWorld("unavailable");
        Block block = world.getBlockAt(16, 64, 32);
        block.setType(Material.SPAWNER);
        CreatureSpawner spawner = (CreatureSpawner) block.getState();
        spawner.setSpawnedType(EntityType.ZOMBIE);
        return new ChunkMock(world, 1, 2) {
            @Override
            public BlockState[] getTileEntities() {
                return new BlockState[]{spawner};
            }
        };
    }

    @Test
    void failedStackLookupRetriesAndRetainsThePreviousMeasurement() throws Exception {
        Chunk chunk = zombieSpawnerChunk();
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger releases = new AtomicInteger();
        SpawnerTestHooks.install(new BukkitSpawnerHook() {
            @Override
            public int getSpawnerStackCount(Location location) {
                reads.incrementAndGet();
                throw new IllegalStateException("provider unavailable");
            }
        });
        runScan(faction, (requested, x, z, generate) ->
                CompletableFuture.completedFuture(new PlatformRuntime.ChunkLease(chunk, releases::incrementAndGet)));
        assertEquals(2, reads.get());
        assertEquals(2, releases.get());
        assertSame(previous, ValueData.get(faction.getId()));
        assertEquals(500, previous.getLastCheckValue());
        assertFalse(previous.isVerified());
    }

    private void runScan(Faction target, PlatformRuntime.ChunkLoader loader) {
        // Run the snapshot worker deterministically between the two scheduled region callbacks.
        AsyncExecutor.install(new AsyncExecutor.Provider() {
            @Override
            public <T> CompletableFuture<T> supply(String name, AsyncExecutor.Lane lane, Supplier<T> task) {
                return CompletableFuture.completedFuture(task.get());
            }
        });
        try {
            new FactionValueCheck(target, loader);
            server.getScheduler().performTicks(40);
        } finally {
            AsyncExecutor.install(FactionsPlugin.getInstance().getManagedExecutors());
        }
    }

    @Test
    void disablingTopDuringALoadReleasesTheLeaseWithoutScanningOrRetrying() {
        World world = server.addSimpleWorld("unavailable");
        CompletableFuture<PlatformRuntime.ChunkLease> pending = new CompletableFuture<>();
        AtomicInteger requests = new AtomicInteger();
        AtomicInteger released = new AtomicInteger();
        new FactionValueCheck(faction, (requested, x, z, generate) -> {
            requests.incrementAndGet();
            return pending;
        });
        server.getScheduler().performTicks(6);
        assertEquals(1, requests.get());

        ConfigurationTestFiles.set(FactionsPlugin.getInstance(), "factions.yml", "factiontop-settings.enabled", false);
        AtlasConfig.getInstance().reload();
        pending.complete(new PlatformRuntime.ChunkLease(world.getChunkAt(1, 2), released::incrementAndGet));
        assertEquals(1, released.get());
        server.getScheduler().performTicks(30);
        assertEquals(1, requests.get());
        assertSame(previous, ValueData.get(faction.getId()));
        assertEquals(500, previous.getLastCheckValue());
    }

    @Test
    void slowChunkLoadsRespectTheOutstandingLimitAcrossTicks() {
        ConfigurationTestFiles.set(FactionsPlugin.getInstance(), "factions.yml", "factiontop-settings.chunks-per-tick", 1);
        AtlasConfig.getInstance().reload();
        server.addSimpleWorld("unavailable");
        FLocation next = missing.getRelative(1, 0);
        Board.getInstance().setFactionAt(faction, next);
        faction.getBaseRegion().addClaim(next);
        List<CompletableFuture<PlatformRuntime.ChunkLease>> pending = new ArrayList<>();
        new FactionValueCheck(faction, (world, x, z, generate) -> {
            CompletableFuture<PlatformRuntime.ChunkLease> load = new CompletableFuture<>();
            pending.add(load);
            return load;
        });
        for (int attempt = 1; attempt <= 4; attempt++) {
            server.getScheduler().performTicks(15);
            assertEquals(attempt, pending.size());
            pending.get(attempt - 1).completeExceptionally(new IllegalStateException("load failed"));
        }
        server.getScheduler().performTicks(15);
        assertEquals(4, pending.size());
        assertSame(previous, ValueData.get(faction.getId()));
        assertTrue(previous.isScanIncomplete());
    }

    @Test
    void missingWorldWithNoPriorScanCannotPublishZero() {
        ValueData.remove(faction.getId());
        new FactionValueCheck(faction);
        server.getScheduler().performTicks(25);
        assertNull(ValueData.get(faction.getId()));
    }

    @Test
    void staleBaseMembershipOutsideOwnedLandIsExcluded() {
        Board.getInstance().removeAt(missing);
        faction.getBaseRegion().addClaim(missing);
        new FactionValueCheck(faction);
        server.getScheduler().performTicks(6);
        FactionValue result = ValueData.get(faction.getId());
        assertTrue(result.isVerified());
        assertEquals(0, result.calculate());
    }

    @Test
    void changedOwnershipForcesFreshPassBeforePublishing() {
        Board.getInstance().removeAt(missing);
        new FactionValueCheck(faction);
        Board.getInstance().setFactionAt(faction, missing);
        faction.getBaseRegion().addClaim(missing);
        server.getScheduler().performTicks(25);
        assertSame(previous, ValueData.get(faction.getId()));
        assertTrue(previous.isScanIncomplete());
    }

    @Test
    void reloadBetweenFactionsReportsPartialUntilTheNextCompleteUpdate() {
        PlayerMock spectator = server.addPlayer("Reader");
        Board.getInstance().removeAt(missing);
        Faction second = Factions.getInstance().createFaction();
        ValueData.remove(faction.getId());
        try {
            FactionTopUpdate.start();
            for (int tick = 0; tick < 20 && !ValueData.contains(faction.getId())
                    && !ValueData.contains(second.getId()); tick++) {
                server.getScheduler().performOneTick();
            }
            assertTrue(ValueData.contains(faction.getId()) ^ ValueData.contains(second.getId()));
            AtlasConfig.getInstance().reload();
            server.getScheduler().performTicks(40);
            String messages = drainMessages(spectator);
            assertTrue(messages.contains("incomplete scans"));
            assertFalse(messages.contains("has been updated"));

            FactionTopUpdate.start();
            server.getScheduler().performTicks(40);
            assertTrue(drainMessages(spectator).contains("has been updated"));
            assertTrue(ValueData.get(faction.getId()).isVerified());
            assertTrue(ValueData.get(second.getId()).isVerified());
        } finally {
            ValueData.remove(second.getId());
        }
    }

    private String drainMessages(PlayerMock player) {
        StringBuilder result = new StringBuilder();
        String message;
        while ((message = player.nextMessage()) != null) result.append(message);
        return result.toString();
    }

    @Test
    void reloadingRulesBetweenScansDiscardsTheOldAttempt() {
        Board.getInstance().removeAt(missing);
        FactionValueCheck scan = new FactionValueCheck(faction);
        AtlasConfig.getInstance().reload();
        scan.run();
        assertSame(previous, ValueData.get(faction.getId()));
        scan.run();
        assertNotSame(previous, ValueData.get(faction.getId()));
        assertTrue(ValueData.get(faction.getId()).isVerified());
    }

    @Test
    void lateCompletionCannotResurrectADisbandedFaction() {
        Board.getInstance().removeAt(missing);
        new FactionValueCheck(faction);
        Factions.getInstance().removeFaction(faction.getId());
        assertNull(ValueData.get(faction.getId()));
        server.getScheduler().performTicks(10);
        assertNull(ValueData.get(faction.getId()));
    }
}
