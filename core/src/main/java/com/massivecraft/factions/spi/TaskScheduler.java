package com.massivecraft.factions.spi;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

public interface TaskScheduler extends AutoCloseable {

    TaskHandle runGlobal(String name, Runnable task);

    TaskHandle runGlobalDelayed(String name, long delayTicks, Runnable task);

    TaskHandle runGlobalRepeating(String name, long delayTicks, long periodTicks, Runnable task);

    TaskHandle runAtLocation(String name, Location location, Runnable task);

    TaskHandle runAtLocationDelayed(String name, Location location, long delayTicks,
                                    Runnable task);

    TaskHandle runAtLocationRepeating(String name, Location location, long delayTicks,
                                      long periodTicks, Runnable task);

    TaskHandle runForEntity(String name, Entity entity, Runnable task);

    TaskHandle runForEntityDelayed(String name, Entity entity, long delayTicks, Runnable task);

    TaskHandle runForEntityRepeating(String name, Entity entity, long delayTicks,
                                     long periodTicks, Runnable task);

    /** Whether plugin shutdown can synchronously restore state on every online player. */
    default boolean ownsEntitiesOnShutdown() {
        return false;
    }

    boolean isOwnedByCurrentThread(Location location);

    boolean isOwnedByCurrentThread(Entity entity);

    TaskHandle runAsync(String name, AsyncExecutor.Lane lane, Runnable task);

    TaskHandle runAsyncRepeating(String name, long delayTicks, long periodTicks,
                                 AsyncExecutor.Lane lane, OverlapPolicy overlapPolicy,
                                 Runnable task);

    int getActiveTaskCount();

    boolean cancel(int taskId);

    void cancelAll();

    @Override
    void close();

    enum OverlapPolicy {
        SKIP,
        ALLOW
    }

    interface TaskHandle {

        String getName();

        int getTaskId();

        boolean isCancelled();

        void cancel();
    }
}
