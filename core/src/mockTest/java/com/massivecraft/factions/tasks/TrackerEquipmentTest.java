package com.massivecraft.factions.tasks;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.elapsed.objects.CachedPlayers;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ServiceLoader;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrackerEquipmentTest extends GameplayTest {

    private final List<ItemStack> received = new ArrayList<>();
    private final List<Runnable> pendingViewerTasks = new ArrayList<>();
    private PlatformRuntime original;
    private PlayerMock viewer;
    private PlayerMock target;
    private Faction faction;
    private TrackerUpdate tracker;
    private int packetJobs;
    private boolean rejectRestore;
    private boolean delayViewer;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        viewer = player("Alice", Permission.CREATE, Permission.FOCUS);
        faction = create(viewer, "River");
        target = player("Bob");
        target.getInventory().setHelmet(new ItemStack(Material.DIAMOND_HELMET));
        original = Platform.get();
        PlatformProvider provider = ServiceLoader.load(PlatformProvider.class).iterator().next();
        PlatformRuntime.Builder builder = new PlatformRuntime.Builder();
        builder.useScheduler(provider, "test scheduler", scheduler());
        builder.useChunkLoader(provider, "test chunks", original::acquireChunk);
        builder.useEquipmentSender(provider, "test equipment", (recipient, subject, item, slot) -> {
            if (rejectRestore && item.getType() == Material.DIAMOND_HELMET) {
                throw new RejectedExecutionException("First restore rejected");
            }
            if (recipient == viewer && subject == target) received.add(item.clone());
        });
        install(builder.build());
        // Count packet submissions deterministically without running Bukkit calls on a worker.
        AsyncExecutor.install(new AsyncExecutor.Provider() {
            @Override
            public <T> CompletableFuture<T> supply(String name, AsyncExecutor.Lane lane, Supplier<T> task) {
                if (lane != AsyncExecutor.Lane.PACKET) return plugin.getManagedExecutors().supply(name, lane, task);
                packetJobs++;
                CompletableFuture<T> result = new CompletableFuture<>();
                try {
                    result.complete(task.get());
                } catch (RuntimeException failure) {
                    result.completeExceptionally(failure);
                }
                return result;
            }
        });
        TrackerUpdate.initialize();
        tracker = new TrackerUpdate();
    }

    private TaskScheduler scheduler() {
        // Simulate a viewer owned by a different Folia region, with control over delivery order.
        return (TaskScheduler) Proxy.newProxyInstance(TaskScheduler.class.getClassLoader(),
                new Class<?>[]{TaskScheduler.class}, (proxy, method, args) -> {
                    if (delayViewer && method.getName().equals("isOwnedByCurrentThread") && args[0] == viewer) {
                        return false;
                    }
                    if (delayViewer && method.getName().equals("runForEntity") && args[1] == viewer) {
                        pendingViewerTasks.add((Runnable) args[2]);
                        return null;
                    }
                    return method.invoke(plugin.getTaskScheduler(), args);
                });
    }

    @AfterEach
    void restorePlatform() throws ReflectiveOperationException {
        TrackerUpdate.clearAll();
        AsyncExecutor.install(plugin.getManagedExecutors());
        if (original != null) install(original);
    }

    private void install(PlatformRuntime platform) throws ReflectiveOperationException {
        Field runtime = Platform.class.getDeclaredField("runtime");
        runtime.setAccessible(true);
        runtime.set(null, platform);
    }

    @Test
    void highlightAndRestoreStayOffThePacketExecutor() {
        highlight();
        assertEquals(4, received.size());
        TrackerUpdate.untrack(viewer.getUniqueId());
        advanceTracker(39);
        assertEquals(8, received.size());
        assertEquals(Material.DIAMOND_HELMET, received.get(4).getType());
        assertEquals(0, packetJobs);
    }

    @Test
    void anotherFactionsFocusDoesNotHideTheViewersRelationHighlight() {
        Faction other = create(player("Clara", Permission.CREATE), "Grove");
        TrackerUpdate.focus(other.getId(), target.getUniqueId());
        highlight();
        assertEquals(4, received.size());
        assertEquals(Color.fromRGB(255, 25, 25), ((LeatherArmorMeta) received.get(0).getItemMeta()).getColor());
    }

    @Test
    void ownFocusTakesPrecedenceOverTheRelationHighlight() {
        dispatch(viewer, "focus Bob");
        highlight();
        assertEquals(4, received.size());
        assertEquals(Color.fromRGB(255, 241, 51), ((LeatherArmorMeta) received.get(0).getItemMeta()).getColor());
    }

    @Test
    void focusFollowsTheViewerOwnerAndChecksForCancellationOnDelivery() {
        delayViewer = true;
        assertThrows(IllegalStateException.class, () ->
                Platform.get().sendArmorUpdate(viewer, target, new ItemStack(Material.AIR), 4));
        dispatch(viewer, "focus Bob");
        advanceTracker(1);
        assertEquals(1, pendingViewerTasks.size());
        assertEquals(0, received.size());
        dispatch(viewer, "focus Bob");
        delayViewer = false;
        pendingViewerTasks.remove(0).run();
        assertEquals(0, received.size());
    }

    @Test
    void firstFocusAfterDisconnectReactivatesTheTarget() {
        dispatch(viewer, "focus Bob");
        assertEquals(target.getUniqueId(), TrackerUpdate.getFocusedPlayer(faction.getId()));
        plugin.clearPlayerRuntimeState(member(target));
        assertNull(TrackerUpdate.getFocusedPlayer(faction.getId()));
        assertNull(faction.getFocused());
        dispatch(viewer, "focus Bob");
        assertEquals(target.getUniqueId(), TrackerUpdate.getFocusedPlayer(faction.getId()));
        dispatch(viewer, "focus Bob");
        assertNull(faction.getFocused());
    }

    @Test
    void startupClearsAnOldFocusNameWithoutDisturbingAnActiveFocus() {
        dispatch(viewer, "focus Bob");
        Factions.getInstance().save(true);
        TrackerUpdate.clearAll();
        Factions.getInstance().load();
        plugin.runStorageChecks();
        Faction restored = Factions.getInstance().getFactionById(faction.getId());
        assertNull(restored.getFocused());
        dispatch(viewer, "focus Bob");
        plugin.runStorageChecks();
        assertEquals("Bob", restored.getFocused());
        assertEquals(target.getUniqueId(), TrackerUpdate.getFocusedPlayer(faction.getId()));
    }

    @Test
    void storedNameWithoutAnActiveTargetDoesNotToggleFocusOff() {
        faction.setFocused("Bob");
        dispatch(viewer, "focus Bob");
        assertEquals(target.getUniqueId(), TrackerUpdate.getFocusedPlayer(faction.getId()));
    }

    @Test
    void failedRestoreIsRetriedAndOnlyForgottenAfterDelivery() {
        highlight();
        TrackerUpdate.untrack(viewer.getUniqueId());
        rejectRestore = true;
        advanceTracker(39);
        assertEquals(4, received.size());
        assertEquals(1, TrackerUpdate.getVisualEquipmentCount());
        rejectRestore = false;
        target.getInventory().setHelmet(new ItemStack(Material.GOLDEN_HELMET));
        advanceTracker(20);
        assertEquals(8, received.size());
        assertEquals(Material.GOLDEN_HELMET, received.get(4).getType());
        assertEquals(0, TrackerUpdate.getVisualEquipmentCount());
    }

    @Test
    void delayedRestoreCannotOverwriteANewerHighlight() {
        highlight();
        TrackerUpdate.untrack(viewer.getUniqueId());
        delayViewer = true;
        advanceTracker(39);
        assertEquals(1, pendingViewerTasks.size());
        assertEquals(1, TrackerUpdate.getVisualEquipmentCount());
        delayViewer = false;
        highlight();
        assertEquals(8, received.size());
        pendingViewerTasks.remove(0).run();
        assertEquals(8, received.size());
        assertEquals(1, TrackerUpdate.getVisualEquipmentCount());
    }

    @Test
    void shutdownRestoresLiveArmorOnTheBukkitOwner() {
        highlight();
        TrackerUpdate.shutdown(Platform.get().getTaskScheduler());
        assertEquals(8, received.size());
        assertEquals(Material.DIAMOND_HELMET, received.get(4).getType());
        assertEquals(0, TrackerUpdate.getVisualEquipmentCount());
    }

    private void highlight() {
        TrackerUpdate.track(viewer.getUniqueId(), new CachedPlayers(
                Collections.singletonMap(target.getUniqueId(), Relation.ENEMY)));
        advanceTracker(1);
    }

    private void advanceTracker(int count) {
        for (int i = 0; i < count; i++) tracker.run();
        ticks(2);
    }
}
