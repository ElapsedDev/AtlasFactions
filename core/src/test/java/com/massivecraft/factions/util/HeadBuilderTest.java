package com.massivecraft.factions.util;

import com.massivecraft.factions.spi.AsyncExecutor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadBuilderTest {

    private ExecutorService executor;

    @BeforeEach
    void installExecutor() {
        executor = Executors.newSingleThreadExecutor();
        AsyncExecutor.install(new AsyncExecutor.Provider() {
            @Override
            public <T> CompletableFuture<T> supply(String name, AsyncExecutor.Lane lane,
                                                    Supplier<T> task) {
                return CompletableFuture.supplyAsync(task, executor);
            }
        });
    }

    @AfterEach
    void shutdownExecutor() {
        AsyncExecutor.reset();
        executor.shutdownNow();
    }

    @Test
    void coldRequestsReturnImmediatelyAndShareOneLookup() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        HeadBuilder builder = builder(playerName -> {
            calls.incrementAndGet();
            started.countDown();
            release.await(2L, TimeUnit.SECONDS);
            return new HeadBuilder.ProfileTexture("uuid", "texture");
        });

        CompletableFuture<String> first = assertTimeoutPreemptively(
                Duration.ofMillis(100L),
                () -> builder.requestPlayerTexture("ExamplePlayer")
        );
        assertTrue(started.await(2L, TimeUnit.SECONDS));

        CompletableFuture<String> second = assertTimeoutPreemptively(
                Duration.ofMillis(100L),
                () -> builder.requestPlayerTexture("exampleplayer")
        );

        assertSame(first, second);
        assertEquals(1, builder.getPendingLookupCount());

        release.countDown();
        assertEquals("texture", first.join());
        assertEquals("texture", second.join());
        assertEquals(1, calls.get());
        assertEquals(0, builder.getPendingLookupCount());
        builder.close();
    }

    @Test
    void missingTexturesUseTheShortNegativeCache() {
        AtomicInteger calls = new AtomicInteger();
        AtomicLong time = new AtomicLong(1_000L);
        HeadBuilder builder = new HeadBuilder(
                playerName -> {
                    calls.incrementAndGet();
                    return null;
                },
                Logger.getAnonymousLogger(),
                time::get
        );

        assertNull(builder.requestPlayerTexture("Missing").join());
        assertNull(builder.requestPlayerTexture("missing").join());
        assertEquals(1, calls.get());

        time.addAndGet(61_000L);
        assertNull(builder.requestPlayerTexture("Missing").join());
        assertEquals(2, calls.get());
        builder.close();
    }

    @Test
    void shutdownCancelsPendingLookupsAndRejectsNewOnes() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        HeadBuilder builder = builder(playerName -> {
            started.countDown();
            release.await(2L, TimeUnit.SECONDS);
            return new HeadBuilder.ProfileTexture("uuid", "texture");
        });

        CompletableFuture<String> pending = builder.requestPlayerTexture("ExamplePlayer");
        assertTrue(started.await(2L, TimeUnit.SECONDS));

        builder.close();
        release.countDown();

        assertTrue(pending.isCancelled());
        assertNull(builder.requestPlayerTexture("AnotherPlayer").join());
        assertEquals(0, builder.getPendingLookupCount());
    }

    private HeadBuilder builder(HeadBuilder.TextureLookup lookup) {
        return new HeadBuilder(lookup, Logger.getAnonymousLogger(), System::currentTimeMillis);
    }
}
