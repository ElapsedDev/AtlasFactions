package com.massivecraft.factions.spi;

import org.bukkit.entity.Entity;

import java.util.Objects;

public final class WarmupScheduler {

    private static final Provider DEFAULT_PROVIDER = new UnavailableProvider();
    private static Provider provider = DEFAULT_PROVIDER;

    private WarmupScheduler() {}

    public static void install(Provider provider) {
        WarmupScheduler.provider = Objects.requireNonNull(provider, "provider");
    }

    public static void reset() {
        provider = DEFAULT_PROVIDER;
    }

    public static int schedule(Entity entity, Runnable task, long delayTicks) {
        return provider.schedule(entity, task, delayTicks);
    }

    public static boolean cancel(int taskId) {
        return provider.cancel(taskId);
    }

    public interface Provider {

        int schedule(Entity entity, Runnable task, long delayTicks);

        boolean cancel(int taskId);
    }

    private static final class UnavailableProvider implements Provider {

        @Override
        public int schedule(Entity entity, Runnable task, long delayTicks) {
            throw new IllegalStateException("Warmup scheduling is unavailable outside an active platform.");
        }

        @Override
        public boolean cancel(int taskId) {
            return false;
        }
    }
}
