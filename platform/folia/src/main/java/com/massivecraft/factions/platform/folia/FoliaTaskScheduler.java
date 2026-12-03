package com.massivecraft.factions.platform.folia;

import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.spi.TaskScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class FoliaTaskScheduler implements TaskScheduler {

    private final JavaPlugin plugin;
    private final Logger logger;
    private final Set<TrackedTask> tasks;
    private final AtomicInteger taskIds;
    private final AtomicBoolean closed;

    public FoliaTaskScheduler(JavaPlugin plugin) {
        if (plugin == null) throw new NullPointerException("plugin");

        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.tasks = Collections.newSetFromMap(new ConcurrentHashMap<>());
        this.taskIds = new AtomicInteger(1);
        this.closed = new AtomicBoolean();
    }

    @Override
    public TaskHandle runGlobal(String name, Runnable task) {
        return schedule(name, false, (callback, retired) -> plugin.getServer()
                .getGlobalRegionScheduler()
                .run(plugin, callback), task);
    }

    @Override
    public TaskHandle runGlobalDelayed(String name, long delayTicks, Runnable task) {
        requireDelay(delayTicks);

        return schedule(name, false, (callback, retired) -> plugin.getServer()
                .getGlobalRegionScheduler()
                .runDelayed(plugin, callback, foliaDelay(delayTicks)), task);
    }

    @Override
    public TaskHandle runGlobalRepeating(String name, long delayTicks, long periodTicks,
                                         Runnable task) {
        requireDelay(delayTicks);
        requirePeriod(periodTicks);

        return schedule(name, true, (callback, retired) -> plugin.getServer()
                .getGlobalRegionScheduler()
                .runAtFixedRate(
                        plugin,
                        callback,
                        foliaDelay(delayTicks),
                        periodTicks
                ), task);
    }

    @Override
    public TaskHandle runAtLocation(String name, Location location, Runnable task) {
        Location ownedLocation = requireLocation(location);
        return schedule(name, false, (callback, retired) -> plugin.getServer()
                .getRegionScheduler()
                .run(plugin, ownedLocation, callback), task);
    }

    @Override
    public TaskHandle runAtLocationDelayed(String name, Location location, long delayTicks,
                                           Runnable task) {
        requireDelay(delayTicks);
        Location ownedLocation = requireLocation(location);

        return schedule(name, false, (callback, retired) -> plugin.getServer()
                .getRegionScheduler()
                .runDelayed(plugin, ownedLocation, callback, foliaDelay(delayTicks)), task);
    }

    @Override
    public TaskHandle runAtLocationRepeating(String name, Location location, long delayTicks,
                                             long periodTicks, Runnable task) {
        requireDelay(delayTicks);
        requirePeriod(periodTicks);
        Location ownedLocation = requireLocation(location);

        return schedule(name, true, (callback, retired) -> plugin.getServer()
                .getRegionScheduler()
                .runAtFixedRate(
                        plugin,
                        ownedLocation,
                        callback,
                        foliaDelay(delayTicks),
                        periodTicks
                ), task);
    }

    @Override
    public TaskHandle runForEntity(String name, Entity entity, Runnable task) {
        if (entity == null) throw new NullPointerException("entity");

        return schedule(name, false, (callback, retired) -> entity.getScheduler()
                .run(plugin, callback, retired), task);
    }

    @Override
    public TaskHandle runForEntityDelayed(String name, Entity entity, long delayTicks,
                                          Runnable task) {
        if (entity == null) throw new NullPointerException("entity");
        requireDelay(delayTicks);

        return schedule(name, false, (callback, retired) -> entity.getScheduler()
                .runDelayed(plugin, callback, retired, foliaDelay(delayTicks)), task);
    }

    @Override
    public TaskHandle runForEntityRepeating(String name, Entity entity, long delayTicks,
                                            long periodTicks, Runnable task) {
        if (entity == null) throw new NullPointerException("entity");
        requireDelay(delayTicks);
        requirePeriod(periodTicks);

        return schedule(name, true, (callback, retired) -> entity.getScheduler()
                .runAtFixedRate(
                        plugin,
                        callback,
                        retired,
                        foliaDelay(delayTicks),
                        periodTicks
                ), task);
    }

    @Override
    public boolean isOwnedByCurrentThread(Location location) {
        Location ownedLocation = requireLocation(location);
        return Bukkit.isOwnedByCurrentRegion(ownedLocation);
    }

    @Override
    public boolean isOwnedByCurrentThread(Entity entity) {
        if (entity == null) throw new NullPointerException("entity");
        return Bukkit.isOwnedByCurrentRegion(entity);
    }

    @Override
    public TaskHandle runAsync(String name, AsyncExecutor.Lane lane, Runnable task) {
        requireOpen();

        CompletableFuture<Void> future = submitAsync(name, lane, task);
        TrackedTask handle = new TrackedTask(name);
        handle.attachFuture(future);
        tasks.add(handle);
        future.whenComplete((ignored, failure) -> handle.finish());
        return handle;
    }

    @Override
    public TaskHandle runAsyncRepeating(String name, long delayTicks, long periodTicks,
                                        AsyncExecutor.Lane lane, OverlapPolicy overlapPolicy,
                                        Runnable task) {
        requireDelay(delayTicks);
        requirePeriod(periodTicks);
        if (overlapPolicy == null) throw new NullPointerException("overlapPolicy");

        AtomicBoolean running = new AtomicBoolean();
        Runnable trigger = () -> {
            if (overlapPolicy == OverlapPolicy.SKIP && !running.compareAndSet(false, true)) return;

            CompletableFuture<Void> future = submitAsync(name, lane, task);
            if (overlapPolicy == OverlapPolicy.SKIP) {
                future.whenComplete((ignored, failure) -> running.set(false));
            }
        };

        return runGlobalRepeating(name, delayTicks, periodTicks, trigger);
    }

    @Override
    public int getActiveTaskCount() {
        return tasks.size();
    }

    @Override
    public boolean cancel(int taskId) {
        for (TrackedTask task : tasks) {
            if (task.getTaskId() != taskId) continue;

            task.cancel();
            return true;
        }

        return false;
    }

    @Override
    public void cancelAll() {
        closed.set(true);

        for (TrackedTask task : new ArrayList<>(tasks)) {
            task.cancel();
        }

        tasks.clear();
    }

    @Override
    public void close() {
        cancelAll();
    }

    private TaskHandle schedule(String name, boolean repeating, NativeSchedule action,
                                Runnable task) {
        requireOpen();
        if (task == null) throw new NullPointerException("task");

        TrackedTask handle = new TrackedTask(name);
        tasks.add(handle);

        Consumer<ScheduledTask> callback = scheduledTask -> {
            try {
                guarded(name, task).run();
            } finally {
                if (!repeating) handle.finish();
            }
        };

        try {
            ScheduledTask scheduledTask = action.schedule(callback, handle::retire);
            if (scheduledTask == null) {
                handle.retire();
            } else {
                handle.attachScheduledTask(scheduledTask);
            }
        } catch (RuntimeException | Error failure) {
            handle.retire();
            throw failure;
        }

        return handle;
    }

    private Runnable guarded(String name, Runnable task) {
        return () -> {
            try {
                task.run();
            } catch (Exception exception) {
                logger.log(Level.SEVERE, "Scheduled task failed: " + name, exception);
            }
        };
    }

    private CompletableFuture<Void> submitAsync(String name, AsyncExecutor.Lane lane,
                                                 Runnable task) {
        if (lane == null) throw new NullPointerException("lane");
        if (task == null) throw new NullPointerException("task");

        switch (lane) {
            case PACKET:
                return AsyncExecutor.runPacket(name, task);
            case STORAGE:
                return AsyncExecutor.runStorage(name, task);
            case IO:
                return AsyncExecutor.runIo(name, task);
            case WORKER:
            default:
                return AsyncExecutor.runWorker(name, task);
        }
    }

    private Location requireLocation(Location location) {
        if (location == null) throw new NullPointerException("location");
        if (location.getWorld() == null) {
            throw new IllegalArgumentException("location must have a world");
        }
        return location.clone();
    }

    private long foliaDelay(long delayTicks) {
        return Math.max(1L, delayTicks);
    }

    private void requireOpen() {
        if (!closed.get()) return;
        throw new IllegalStateException("Task scheduler is closed");
    }

    private void requireDelay(long delayTicks) {
        if (delayTicks < 0L) throw new IllegalArgumentException("delayTicks cannot be negative");
    }

    private void requirePeriod(long periodTicks) {
        if (periodTicks < 1L) throw new IllegalArgumentException("periodTicks must be at least 1");
    }

    private interface NativeSchedule {

        ScheduledTask schedule(Consumer<ScheduledTask> callback, Runnable retired);
    }

    private final class TrackedTask implements TaskHandle {

        private final int taskId;
        private final String name;
        private final AtomicBoolean cancelled;

        private volatile ScheduledTask scheduledTask;
        private volatile CompletableFuture<?> future;

        private TrackedTask(String name) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Task name cannot be empty");
            }

            this.taskId = taskIds.getAndIncrement();
            this.name = name;
            this.cancelled = new AtomicBoolean();
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public int getTaskId() {
            return taskId;
        }

        @Override
        public boolean isCancelled() {
            return cancelled.get();
        }

        @Override
        public void cancel() {
            if (!cancelled.compareAndSet(false, true)) return;

            ScheduledTask currentTask = scheduledTask;
            CompletableFuture<?> currentFuture = future;

            if (currentTask != null) currentTask.cancel();
            if (currentFuture != null) currentFuture.cancel(false);
            tasks.remove(this);
        }

        private void attachScheduledTask(ScheduledTask task) {
            this.scheduledTask = task;
            if (cancelled.get()) task.cancel();
        }

        private void attachFuture(CompletableFuture<?> future) {
            this.future = future;
            if (cancelled.get()) future.cancel(false);
        }

        private void finish() {
            tasks.remove(this);
        }

        private void retire() {
            cancelled.set(true);
            tasks.remove(this);
        }
    }
}
