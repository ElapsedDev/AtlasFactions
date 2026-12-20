package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.integration.spawners.SpawnerHook;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.objects.BlockCoordinates;
import com.massivecraft.factions.objects.ChunkCoordinates;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.structure.FactionSpawnerValue;
import com.massivecraft.factions.structure.FactionValue;
import com.massivecraft.factions.util.ItemFingerprint;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

public class FactionValueCheck implements Runnable {

    private static final int MAX_ATTEMPTS = 2;

    private final AtlasConfig config = AtlasConfig.getInstance();
    private final Faction faction;
    private final CompatibilityAdapter compatibility;
    private final PlatformRuntime.ChunkLoader chunkLoader;
    private final TaskScheduler scheduler;
    private FactionTopSettings settings;
    private final Queue<ChunkCoordinates> queueChunks = new ArrayDeque<>();
    private final FactionValue cachedValue;
    private Set<ChunkCoordinates> plannedChunks;
    private TaskScheduler.TaskHandle task;
    private FactionValue factionValue;
    private int attempt;
    private int successfulChunks;
    private int missingChunks;
    private int failedChunks;
    private int pendingChunks;
    private Throwable firstFailure;

    public FactionValueCheck(Faction faction) {
        this(faction, Platform.get()::acquireChunk);
    }

    FactionValueCheck(Faction faction, PlatformRuntime.ChunkLoader chunkLoader) {
        this.faction = faction;
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        this.compatibility = Compatibility.get();
        this.chunkLoader = chunkLoader;
        this.scheduler = plugin.getTaskScheduler();

        this.cachedValue = ValueData.get(faction.getId());
        beginAttempt();

        this.task = scheduler.runGlobalRepeating(
                "faction-value-check-" + faction.getId(),
                0L,
                5L,
                this
        );
    }

    @Override
    public synchronized void run() {

        if (task == null || task.isCancelled()) return;
        if (!config.getFactionTop().isEnabled()) {
            // Let existing callbacks release their leases before retiring this scan.
            if (pendingChunks == 0) {
                task.cancel();
                task = null;
                FactionTopUpdate.next(false);
            }
            return;
        }
        if (queueChunks.isEmpty()) {
            if (pendingChunks == 0) finishUpdate();
            return;
        }

        int chunksPerTick = settings.getChunksPerTick();
        for (int i = 0; i < chunksPerTick && pendingChunks < chunksPerTick; i++) {

            ChunkCoordinates coordinates = queueChunks.poll();
            if (coordinates == null) break;

            World world = Bukkit.getWorld(coordinates.getWorld());
            if (world == null) {
                missingChunks++;
                continue;
            }

            int cx = coordinates.getX();
            int cz = coordinates.getZ();
            Location chunkLocation = new Location(world, cx << 4, 0.0, cz << 4);
            AtomicBoolean completed = new AtomicBoolean();

            pendingChunks++;

            try {
                chunkLoader.acquire(world, cx, cz, false).whenComplete((lease, loadFailure) -> {
                    if (loadFailure != null || lease == null) {
                        completeFailedChunk(lease, completed, loadFailure);
                        return;
                    }

                    if (!isActive()) {
                        completeFailedChunk(lease, completed, null);
                        return;
                    }

                    try {
                        TaskScheduler.TaskHandle snapshotTask = scheduler.runAtLocation(
                                "faction-value-snapshot",
                                chunkLocation,
                                () -> scanChunk(world, chunkLocation, lease, completed)
                        );

                        if (snapshotTask.isCancelled()) {
                            completeFailedChunk(lease, completed, null);
                        }
                    } catch (RuntimeException failure) {
                        completeFailedChunk(lease, completed, failure);
                    }
                });
            } catch (RuntimeException failure) {
                completeFailedChunk(null, completed, failure);
            }
        }
    }

    private void scanChunk(World world, Location chunkLocation,
                           PlatformRuntime.ChunkLease lease, AtomicBoolean completed) {
        if (!isActive()) {
            completeFailedChunk(lease, completed, null);
            return;
        }

        ChunkSnapshot snapshot;
        int minY;
        int maxY;
        Set<Material> valuedBlocks;

        try {
            snapshot = lease.getChunk().getChunkSnapshot();
            minY = compatibility.getMinHeight(world);
            maxY = compatibility.getMaxHeight(world);
            valuedBlocks = settings.getBlockValues().keySet();
        } catch (RuntimeException failure) {
            completeFailedChunk(lease, completed, failure);
            return;
        }

        try {
            AsyncExecutor.supplyWorker(
                    "faction-value-block-scan",
                    () -> countValuedBlocks(
                            compatibility,
                            snapshot,
                            minY,
                            maxY,
                            valuedBlocks
                    )
            ).whenComplete((blockCounts, scanFailure) -> {
                try {
                    TaskScheduler.TaskHandle applyTask = scheduler.runAtLocation(
                            "faction-value-apply",
                            chunkLocation,
                            () -> {
                                if (scanFailure == null) completeChunk(lease, blockCounts, completed);
                                else completeFailedChunk(lease, completed, scanFailure);
                            }
                    );

                    if (applyTask.isCancelled()) {
                        completeFailedChunk(lease, completed, scanFailure);
                    }
                } catch (RuntimeException failure) {
                    completeFailedChunk(lease, completed, failure);
                }
            });
        } catch (RuntimeException failure) {
            completeFailedChunk(lease, completed, failure);
        }
    }

    static Map<String, Integer> countValuedBlocks(CompatibilityAdapter compatibility,
                                                  ChunkSnapshot snapshot,
                                                  int minY, int maxY,
                                                  Set<Material> valuedBlocks) {
        Map<String, Integer> counts = new HashMap<>();

        if (maxY <= minY) throw new IllegalArgumentException("Invalid chunk height range");

        int minSectionY = minY >> 4;
        int maxSectionY = (maxY - 1) >> 4;

        for (int sectionY = minSectionY; sectionY <= maxSectionY; sectionY++) {
            int sectionIndex = sectionY - minSectionY;

            if (snapshot.isSectionEmpty(sectionIndex)) continue;

            int yStart = sectionY << 4;
            int yEnd = Math.min(yStart + 16, maxY);

            for (int y = Math.max(yStart, minY); y < yEnd; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        Material material = compatibility.getBlockType(snapshot, x, y, z);

                        if (material == Material.AIR || !valuedBlocks.contains(material)) continue;

                        counts.merge(material.name(), 1, Integer::sum);
                    }
                }
            }
        }

        return counts;
    }

    private synchronized void completeChunk(PlatformRuntime.ChunkLease lease,
                                            Map<String, Integer> blockCounts,
                                            AtomicBoolean completed) {
        if (!completed.compareAndSet(false, true)) return;

        try {
            if (!isActive() || blockCounts == null) {
                failedChunks++;
                return;
            }
            processTileEntities(lease.getChunk());
            for (Map.Entry<String, Integer> count : blockCounts.entrySet()) {
                factionValue.mergeBlockValue(count.getKey(), count.getValue());
            }
            successfulChunks++;
        } catch (RuntimeException failure) {
            failedChunks++;
            if (firstFailure == null) firstFailure = failure;
        } finally {
            finishChunk(lease);
        }
    }

    private synchronized void completeFailedChunk(PlatformRuntime.ChunkLease lease,
                                                  AtomicBoolean completed, Throwable failure) {
        if (!completed.compareAndSet(false, true)) return;
        failedChunks++;
        if (firstFailure == null) firstFailure = failure;
        finishChunk(lease);
    }

    private void finishChunk(PlatformRuntime.ChunkLease lease) {
        try {
            if (lease != null) lease.close();
        } catch (RuntimeException failure) {
            failedChunks++;
            if (firstFailure == null) firstFailure = failure;
        } finally {
            pendingChunks--;
        }
    }

    private synchronized boolean isActive() {
        return task != null && !task.isCancelled() && config.getFactionTop().isEnabled();
    }

    private void processTileEntities(Chunk chunk) {
        for (BlockState state : chunk.getTileEntities()) {

            if (state instanceof CreatureSpawner) {
                CreatureSpawner spawner = (CreatureSpawner) state;

                EntityType type = spawner.getSpawnedType();
                if (!settings.getSpawnerValues().containsKey(type)) continue;

                BlockCoordinates coordinates = new BlockCoordinates(
                        state.getX(),
                        state.getY(),
                        state.getZ(),
                        state.getWorld().getName()
                );

                int stackedAmount = SpawnerHook.getInstance().readStackCountForScan(spawner.getLocation());
                FactionSpawnerValue existing = cachedValue == null ? null : cachedValue.getSpawnerValue(coordinates);

                if (existing != null && existing.getEntityType() == type) {
                    existing.setAmount(stackedAmount);
                    factionValue.putSpawnerValue(coordinates, existing);
                } else {
                    factionValue.putSpawnerValue(
                            coordinates,
                            new FactionSpawnerValue(type, stackedAmount)
                    );
                }

                continue;
            }

            if (!(state instanceof Chest)) continue;
            Chest chest = (Chest) state;

            for (ItemStack item : chest.getBlockInventory().getContents()) {
                if (item == null || item.getType() == Material.AIR) continue;

                String serialized = ItemFingerprint.of(item);
                if (!settings.getItemValues().containsKey(serialized)) continue;

                factionValue.mergeItemValue(serialized, item.getAmount());
            }
        }
    }

    private void beginAttempt() {
        attempt++;
        settings = config.getFactionTop();
        missingChunks = 0;
        failedChunks = 0;
        successfulChunks = 0;
        factionValue = new FactionValue(faction);
        plannedChunks = ownedChunks();
        queueChunks.addAll(plannedChunks);
    }

    // Publish only from the global task after every region callback has released its lease.
    private void finishUpdate() {
        Factions factions = Factions.getInstance();
        boolean stillExists = factions.getFactionById(faction.getId()) == faction;
        if (stillExists) {
            boolean complete = successfulChunks == plannedChunks.size() && failedChunks == 0 && missingChunks == 0;
            if (complete) factionValue.setLastCheckValue(factionValue.calculate());
            boolean unchanged = settings == config.getFactionTop()
                    && plannedChunks.equals(ownedChunks());
            if (unchanged && complete) {
                factionValue.setLastCheckTimeStamp(GameTime.millis());
                // A region may disband this faction while the score is being calculated.
                synchronized (factions) {
                    if (factions.getFactionById(faction.getId()) == faction) {
                        ValueData.put(faction.getId(), factionValue);
                        // A concurrent reload can finish invalidating the old scores just before this put.
                        if (settings != config.getFactionTop()) factionValue.setScanIncomplete(true);
                    }
                }
            } else {
                if (attempt < MAX_ATTEMPTS) {
                    beginAttempt();
                    return;
                }
                if (cachedValue != null) cachedValue.setScanIncomplete(true);
                TL.print(Level.WARNING, "Incomplete value scan for faction " + faction.getId()
                        + " after " + attempt + " attempts. Counted " + successfulChunks + ", missing "
                        + missingChunks + ", failed " + failedChunks + ", territory or settings changed " + !unchanged
                        + ". No replacement value was published.", firstFailure);
            }
        }
        task.cancel();
        task = null;
        FactionTopUpdate.next(!stillExists || factionValue.isVerified());
    }

    private Set<ChunkCoordinates> ownedChunks() {
        Set<ChunkCoordinates> chunks = new HashSet<>();
        for (FLocation location : Board.getInstance().getAllClaims(faction)) {
            if (settings.isValueInsideBaseRegion() && !faction.isInsideBaseRegion(location)) continue;
            chunks.add(new ChunkCoordinates(location.getX(), location.getZ(), location.getWorldName()));
        }
        return chunks;
    }
}
