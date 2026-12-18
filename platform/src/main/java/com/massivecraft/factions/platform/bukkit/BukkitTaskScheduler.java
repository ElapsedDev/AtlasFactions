package com.massivecraft.factions.platform.bukkit;

import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class BukkitTaskScheduler implements TaskScheduler {

    private final JavaPlugin plugin;
    private final Logger logger;
    private final Set<TrackedTask> tasks;
    private final AtomicBoolean closed;

    public BukkitTaskScheduler(JavaPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.tasks = Collections.newSetFromMap(new ConcurrentHashMap<>());
        this.closed = new AtomicBoolean();
    }

    @Override
    public TaskHandle runGlobal(String name, Runnable task) {
        return schedule(name, false, handle -> plugin.getServer().getScheduler().runTask(
                plugin,
                guardedOneShot(handle, task)
        ));
    }

    @Override
    public TaskHandle runGlobalDelayed(String name, long delayTicks, Runnable task) {
        requireDelay(delayTicks);

        return schedule(name, false, handle -> plugin.getServer().getScheduler().runTaskLater(
                plugin,
                guardedOneShot(handle, task),
                delayTicks
        ));
    }

    @Override
    public TaskHandle runGlobalRepeating(String name, long delayTicks, long periodTicks,
                                         Runnable task) {
        requireDelay(delayTicks);
        requirePeriod(periodTicks);

        return schedule(name, true, handle -> plugin.getServer().getScheduler().runTaskTimer(
                plugin,
                guarded(name, task),
                delayTicks,
                periodTicks
        ));
    }

    @Override
    public TaskHandle runAtLocation(String name, Location location, Runnable task) {
        if (location == null) throw new NullPointerException("location");
        return runGlobal(name, task);
    }

    @Override
    public TaskHandle runAtLocationDelayed(String name, Location location, long delayTicks,
                                           Runnable task) {
        if (location == null) throw new NullPointerException("location");
        return runGlobalDelayed(name, delayTicks, task);
    }

    @Override
    public TaskHandle runAtLocationRepeating(String name, Location location, long delayTicks,
                                             long periodTicks, Runnable task) {
        if (location == null) throw new NullPointerException("location");
        return runGlobalRepeating(name, delayTicks, periodTicks, task);
    }

    @Override
    public TaskHandle runForEntity(String name, Entity entity, Runnable task) {
        if (entity == null) throw new NullPointerException("entity");
        return runGlobal(name, task);
    }

    @Override
    public TaskHandle runForEntityDelayed(String name, Entity entity, long delayTicks,
                                          Runnable task) {
        if (entity == null) throw new NullPointerException("entity");
        return runGlobalDelayed(name, delayTicks, task);
    }

    @Override
    public TaskHandle runForEntityRepeating(String name, Entity entity, long delayTicks,
                                            long periodTicks, Runnable task) {
        if (entity == null) throw new NullPointerException("entity");
        return runGlobalRepeating(name, delayTicks, periodTicks, task);
    }

    @Override
    public boolean ownsEntitiesOnShutdown() {
        return true;
    }

    @Override
    public boolean isOwnedByCurrentThread(Location location) {
        if (location == null) throw new NullPointerException("location");
        return Bukkit.isPrimaryThread();
    }

    @Override
    public boolean isOwnedByCurrentThread(Entity entity) {
        if (entity == null) throw new NullPointerException("entity");
        return Bukkit.isPrimaryThread();
    }

    @Override
    public TaskHandle runAsync(String name, AsyncExecutor.Lane lane, Runnable task) {
        requireOpen();

        CompletableFuture<Void> future = submitAsync(name, lane, task);
        TrackedTask handle = new TrackedTask(name, false, () -> future.cancel(false));
        handle.attachFuture(future);
        tasks.add(handle);
        future.whenComplete((ignored, failure) -> tasks.remove(handle));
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

    private TaskHandle schedule(String name, boolean repeating, ScheduleAction action) {
        requireOpen();

        TrackedTask handle = new TrackedTask(name, repeating, null);
        BukkitTask bukkitTask = action.schedule(handle);
        handle.attachBukkitTask(bukkitTask);
        tasks.add(handle);
        return handle;
    }

    private Runnable guardedOneShot(TrackedTask handle, Runnable task) {
        return () -> {
            try {
                guarded(handle.getName(), task).run();
            } finally {
                tasks.remove(handle);
            }
        };
    }

    private Runnable guarded(String name, Runnable task) {
        if (task == null) throw new NullPointerException("task");

        return () -> {
            try {
                task.run();
            } catch (Exception exception) {
                logger.log(Level.SEVERE, "Scheduled task failed: " + name, exception);
            }
        };
    }

    private CompletableFuture<Void> submitAsync(String name, AsyncExecutor.Lane lane, Runnable task) {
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

    private interface ScheduleAction {

        BukkitTask schedule(TrackedTask handle);
    }

    private final class TrackedTask implements TaskHandle {

        private final String name;
        private final boolean repeating;
        private final Runnable cancellation;
        private final AtomicBoolean cancelled;

        private volatile BukkitTask bukkitTask;
        private volatile CompletableFuture<?> future;

        private TrackedTask(String name, boolean repeating, Runnable cancellation) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Task name cannot be empty");
            }

            this.name = name;
            this.repeating = repeating;
            this.cancellation = cancellation;
            this.cancelled = new AtomicBoolean();
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public int getTaskId() {
            BukkitTask current = bukkitTask;
            return current == null ? -1 : current.getTaskId();
        }

        @Override
        public boolean isCancelled() {
            return cancelled.get();
        }

        @Override
        public void cancel() {
            if (!cancelled.compareAndSet(false, true)) return;

            BukkitTask currentTask = bukkitTask;
            CompletableFuture<?> currentFuture = future;

            if (currentTask != null) currentTask.cancel();
            if (currentFuture != null) currentFuture.cancel(false);
            if (cancellation != null) cancellation.run();
            tasks.remove(this);
        }

        private void attachBukkitTask(BukkitTask task) {
            this.bukkitTask = task;

            if (cancelled.get()) task.cancel();
        }

        private void attachFuture(CompletableFuture<?> future) {
            this.future = future;

            if (cancelled.get()) future.cancel(false);
        }
    }
}
