package com.massivecraft.factions.spi;


import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

public final class AsyncExecutor {

    private static final Provider UNAVAILABLE_PROVIDER = new UnavailableProvider();

    private static volatile Provider provider = UNAVAILABLE_PROVIDER;

    private AsyncExecutor() {}

    public static void install(Provider provider) {
        AsyncExecutor.provider = Objects.requireNonNull(provider, "provider");
    }

    public static void reset() {
        provider = UNAVAILABLE_PROVIDER;
    }

    public static CompletableFuture<Void> runWorker(String name, Runnable task) {
        return run(name, Lane.WORKER, task);
    }

    public static CompletableFuture<Void> runPacket(String name, Runnable task) {
        return run(name, Lane.PACKET, task);
    }

    public static CompletableFuture<Void> runStorage(String name, Runnable task) {
        return run(name, Lane.STORAGE, task);
    }

    public static CompletableFuture<Void> runIo(String name, Runnable task) {
        return run(name, Lane.IO, task);
    }

    public static <T> CompletableFuture<T> supplyWorker(String name, Supplier<T> task) {
        return provider.supply(name, Lane.WORKER, task);
    }

    public static <T> CompletableFuture<T> supplyStorage(String name, Supplier<T> task) {
        return provider.supply(name, Lane.STORAGE, task);
    }

    public static <T> CompletableFuture<T> supplyIo(String name, Supplier<T> task) {
        return provider.supply(name, Lane.IO, task);
    }

    private static CompletableFuture<Void> run(String name, Lane lane, Runnable task) {
        Objects.requireNonNull(task, "task");

        return provider.supply(name, lane, () -> {
            task.run();
            return null;
        });
    }

    public enum Lane {
        WORKER,
        PACKET,
        STORAGE,
        IO
    }

    public interface Provider {

        <T> CompletableFuture<T> supply(String name, Lane lane, Supplier<T> task);
    }

    private static final class UnavailableProvider implements Provider {

        @Override
        public <T> CompletableFuture<T> supply(String name, Lane lane, Supplier<T> task) {
            throw new IllegalStateException("Asynchronous execution is unavailable outside an active platform.");
        }
    }
}
