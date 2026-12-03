package com.massivecraft.factions.scheduler;

import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.spi.WarmupScheduler;
import org.bukkit.entity.Entity;

import java.util.Objects;

public final class TaskSchedulerWarmups implements WarmupScheduler.Provider {

    private final TaskScheduler taskScheduler;

    public TaskSchedulerWarmups(TaskScheduler taskScheduler) {
        this.taskScheduler = Objects.requireNonNull(taskScheduler, "taskScheduler");
    }

    @Override
    public int schedule(Entity entity, Runnable task, long delayTicks) {
        return taskScheduler.runForEntityDelayed("warmup", entity, delayTicks, task).getTaskId();
    }

    @Override
    public boolean cancel(int taskId) {
        return taskScheduler.cancel(taskId);
    }
}
