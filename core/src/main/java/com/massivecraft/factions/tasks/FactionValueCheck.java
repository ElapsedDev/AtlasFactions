package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.objects.ChunkCoordinates;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.elapsed.objects.*;
import com.massivecraft.factions.integration.spawners.SpawnerHook;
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
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public class FactionValueCheck implements Runnable {

    private final Faction faction;
    private final CompatibilityAdapter compatibility;
    private final PlatformRuntime platform;
    private final TaskScheduler scheduler;
    private final boolean valueInsideBaseRegion;
    private final int chunksPerTick;
    private final Set<Material> valuedBlocks;
    private final Set<EntityType> valuedSpawners;
    private final Set<String> valuedItems;
    private Queue<ChunkCoordinates> queueChunks;
    private TaskScheduler.TaskHandle task;
    private FactionValue factionValue, cachedValue;
    private int pendingChunks;

    public FactionValueCheck(Faction faction) {

        this.faction = faction;
        FactionsPlugin plugin = FactionsPlugin.getInstance();
        this.compatibility = Compatibility.get();
        this.platform = Platform.get();
        this.scheduler = plugin.getTaskScheduler();

        FactionTopSettings settings = AtlasConfig.getInstance().getFactionTop();
        this.valueInsideBaseRegion = settings.isValueInsideBaseRegion();
        this.chunksPerTick = settings.getChunksPerTick();
        this.valuedBlocks = settings.getBlockValues().keySet();
        this.valuedSpawners = settings.getSpawnerValues().keySet();
        this.valuedItems = settings.getItemValues().keySet();

        this.queueChunks = new ArrayDeque<>();

        if (!ValueData.contains(faction.getId())) {
            ValueData.put(faction.getId(), new FactionValue(faction));
        }

        this.factionValue = new FactionValue(faction);
        this.cachedValue = ValueData.get(faction.getId());

        if (faction.getBaseRegion() == null) {

            this.queueChunks = new ArrayDeque<>();

            if (!valueInsideBaseRegion) {
                for (FLocation location : Board.getInstance().getAllClaims(faction)) {
                    this.queueChunks.add(new ChunkCoordinates(location.getX(), location.getZ(), location.getWorldName()));
                }
            }

        } else {
            if (valueInsideBaseRegion) {
                this.queueChunks = getChunks(faction.getBaseRegion());
            } else {
                this.queueChunks = new ArrayDeque<>();

                for (FLocation location : Board.getInstance().getAllClaims(faction)) {
                    this.queueChunks.add(new ChunkCoordinates(location.getX(), location.getZ(), location.getWorldName()));
                }
            }
        }

        this.task = scheduler.runGlobalRepeating(
                "faction-value-check-" + faction.getId(),
                0L,
                5L,
                this
        );
    }

    @Override
    public synchronized void run() {

        if (queueChunks.isEmpty()) {
            if (pendingChunks == 0) finishUpdate();
            return;
        }

        for (int i = 0; i < chunksPerTick; i++) {

            ChunkCoordinates fLocation = this.queueChunks.poll();
            if (fLocation == null || fLocation.getWorld() == null) continue;

            World world = Bukkit.getWorld(fLocation.getWorld());
            if (world == null) continue;

            int cx = (int) fLocation.getX();
            int cz = (int) fLocation.getZ();
            Location chunkLocation = new Location(world, cx << 4, 0.0, cz << 4);
            AtomicBoolean completed = new AtomicBoolean();

            pendingChunks++;

            try {
                platform.acquireChunk(world, cx, cz, false).whenComplete((lease, loadFailure) -> {
                    if (loadFailure != null || lease == null) {
                        completeFailedChunk(null, completed);
                        return;
                    }

                    if (!isActive()) {
                        completeFailedChunk(lease, completed);
                        return;
                    }

                    try {
                        TaskScheduler.TaskHandle snapshotTask = scheduler.runAtLocation(
                                "faction-value-snapshot",
                                chunkLocation,
                                () -> scanChunk(world, chunkLocation, lease, completed)
                        );

                        if (snapshotTask.isCancelled()) {
                            completeFailedChunk(lease, completed);
                        }
                    } catch (RuntimeException | Error failure) {
                        completeFailedChunk(lease, completed);
                    }
                });
            } catch (RuntimeException | Error failure) {
                completeFailedChunk(null, completed);
            }
        }
    }

    private void scanChunk(World world, Location chunkLocation,
                           PlatformRuntime.ChunkLease lease, AtomicBoolean completed) {
        if (!isActive()) {
            completeFailedChunk(lease, completed);
            return;
        }

        Chunk chunk = lease.getChunk();
        ChunkSnapshot snapshot;
        int minY;
        int maxY;
        Set<Material> valuedBlocks;

        try {
            snapshot = chunk.getChunkSnapshot();
            minY = compatibility.getMinHeight(world);
            maxY = compatibility.getMaxHeight(world);
            valuedBlocks = this.valuedBlocks;
        } catch (Throwable failure) {
            completeChunk(lease, null, completed);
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
                            () -> completeChunk(
                                    lease,
                                    scanFailure == null ? blockCounts : null,
                                    completed
                            )
                    );

                    if (applyTask.isCancelled()) {
                        completeFailedChunk(lease, completed);
                    }
                } catch (RuntimeException | Error failure) {
                    completeFailedChunk(lease, completed);
                }
            });
        } catch (RuntimeException | Error failure) {
            completeChunk(lease, null, completed);
        }
    }

    static Map<String, Integer> countValuedBlocks(CompatibilityAdapter compatibility,
                                                  ChunkSnapshot snapshot,
                                                  int minY, int maxY,
                                                  Set<Material> valuedBlocks) {
        Map<String, Integer> counts = new HashMap<>();

        if (maxY <= minY) return counts;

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
            if (isActive() && blockCounts != null) {
                for (Map.Entry<String, Integer> count : blockCounts.entrySet()) {
                    factionValue.mergeBlockValue(count.getKey(), count.getValue());
                }
            }

            if (isActive()) processTileEntities(lease.getChunk());
        } finally {
            finishChunk(lease);
        }
    }

    private synchronized void completeFailedChunk(PlatformRuntime.ChunkLease lease,
                                                  AtomicBoolean completed) {
        if (!completed.compareAndSet(false, true)) return;
        finishChunk(lease);
    }

    private void finishChunk(PlatformRuntime.ChunkLease lease) {
        try {
            if (lease != null) lease.close();
        } finally {
            pendingChunks--;

            if (isActive() && queueChunks.isEmpty() && pendingChunks == 0) finishUpdate();
        }
    }

    private synchronized boolean isActive() {
        return task != null && !task.isCancelled();
    }

    private void processTileEntities(Chunk chunk) {
        for (BlockState state : chunk.getTileEntities()) {

            if (state instanceof CreatureSpawner) {
                CreatureSpawner spawner = (CreatureSpawner) state;

                EntityType type = spawner.getSpawnedType();
                if (!valuedSpawners.contains(type)) continue;

                com.massivecraft.factions.objects.BlockCoordinates coordinates = new com.massivecraft.factions.objects.BlockCoordinates(
                        state.getX(),
                        state.getY(),
                        state.getZ(),
                        state.getWorld().getName()
                );

                int stackedAmount = SpawnerHook.getInstance().getSpawnerStackCount(spawner.getLocation());
                FactionSpawnerValue existing = cachedValue.getSpawnerValue(coordinates);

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
                if (!valuedItems.contains(serialized)) continue;

                factionValue.mergeItemValue(serialized, item.getAmount());
            }
        }
    }

    private void finishUpdate() {
        TaskScheduler.TaskHandle activeTask = task;
        task = null;

        if (activeTask == null || activeTask.isCancelled()) return;
        activeTask.cancel();

        ValueData.put(faction.getId(), factionValue);
        FactionTopUpdate.next();
    }

    private ArrayDeque<ChunkCoordinates> getChunks(Region region) {

        ArrayDeque<ChunkCoordinates> arrayDeque = new ArrayDeque<>();

        for (ChunkCoordinates chunkCoordinates : region.getClaims()) {
            arrayDeque.add(chunkCoordinates);
        }

        return arrayDeque;
    }

}
