package com.massivecraft.factions.lifecycle;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LifecycleResourcesTest {

    @Test
    void closesResourcesInReverseInitializationOrder() {
        LifecycleResources lifecycle = new LifecycleResources(Logger.getAnonymousLogger());
        List<String> closed = new ArrayList<>();

        lifecycle.beginStartup();
        lifecycle.register("first", () -> closed.add("first"));
        lifecycle.register("second", () -> closed.add("second"));
        lifecycle.markRunning();
        lifecycle.shutdown();

        assertEquals(Arrays.asList("second", "first"), closed);
        assertEquals(LifecycleResources.State.STOPPED, lifecycle.getState());
        assertEquals(0, lifecycle.getResourceCount());
    }

    @Test
    void startupFailureRollsBackAndRetainsFailedState() {
        LifecycleResources lifecycle = new LifecycleResources(Logger.getAnonymousLogger());
        List<String> closed = new ArrayList<>();

        lifecycle.beginStartup();
        lifecycle.register("resource", () -> closed.add("resource"));
        lifecycle.failStartup(new IllegalStateException("synthetic failure"));
        lifecycle.shutdown();

        assertEquals(Arrays.asList("resource"), closed);
        assertEquals(LifecycleResources.State.FAILED, lifecycle.getState());
        assertEquals(0, lifecycle.getResourceCount());
    }

    @Test
    void rejectsInvalidLifecycleTransitions() {
        LifecycleResources lifecycle = new LifecycleResources(Logger.getAnonymousLogger());

        assertThrows(IllegalStateException.class, lifecycle::markRunning);
        lifecycle.beginStartup();
        assertThrows(IllegalStateException.class, lifecycle::beginStartup);
        lifecycle.markRunning();
        assertThrows(IllegalStateException.class, lifecycle::markRunning);
    }

    @Test
    void oneCleanupFailureDoesNotPreventRemainingResourcesFromClosing() {
        LifecycleResources lifecycle = new LifecycleResources(Logger.getAnonymousLogger());
        List<String> closed = new ArrayList<>();

        lifecycle.beginStartup();
        lifecycle.register("first", () -> closed.add("first"));
        lifecycle.register("failing", () -> {
            throw new AssertionError("synthetic cleanup failure");
        });
        lifecycle.register("last", () -> closed.add("last"));
        lifecycle.markRunning();
        lifecycle.shutdown();

        assertEquals(Arrays.asList("last", "first"), closed);
        assertEquals(LifecycleResources.State.STOPPED, lifecycle.getState());
    }
}
