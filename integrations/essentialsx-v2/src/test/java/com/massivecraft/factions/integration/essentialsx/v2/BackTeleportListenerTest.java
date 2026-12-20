package com.massivecraft.factions.integration.essentialsx.v2;

import com.earth2me.essentials.ITarget;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackTeleportListenerTest {

    private void teleport(BackTeleportListener listener, PlayerTeleportEvent event) {
        listener.identifyLanding(event);
        listener.onLanding(event);
    }

    private final World world = (World) Proxy.newProxyInstance(World.class.getClassLoader(), new Class<?>[]{World.class},
            (proxy, method, args) -> {
                if ("equals".equals(method.getName())) return proxy == args[0];
                throw new AssertionError(method.getName());
            });

    private Player player() {
        UUID id = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    if ("getUniqueId".equals(method.getName())) return id;
                    throw new AssertionError(method.getName());
                });
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void finalLandingRechecksSafeRelocationAndLateClaimChanges(boolean relocated) {
        Player player = player();
        Location saved = new Location(world, 15.5, 70, 32.5);
        ITarget back = () -> saved;
        AtomicBoolean claimed = new AtomicBoolean();
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> claimed.get() || location.getBlockX() >= 16);
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));
        if (!relocated) claimed.set(true);
        Location landing = relocated ? saved.clone().add(1, 2, 0) : saved.clone();
        PlayerTeleportEvent event = new PlayerTeleportEvent(player, saved, landing,
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, event);
        assertTrue(event.isCancelled());

        PlayerTeleportEvent later = new PlayerTeleportEvent(player, saved, landing,
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, later);
        assertFalse(later.isCancelled());
    }

    @Test
    void aListenerRedirectCannotBypassTheFinalClaimCheck() {
        Player player = player();
        Location saved = new Location(world, 15.5, 70, 32.5);
        ITarget back = () -> saved;
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> location.getBlockX() >= 16);
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));
        PlayerTeleportEvent actual = new PlayerTeleportEvent(player, saved, saved.clone(),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        listener.identifyLanding(actual);
        actual.setTo(saved.clone().add(80, 0, 0));
        listener.onLanding(actual);
        assertTrue(actual.isCancelled());
    }

    @Test
    void unrelatedTeleportsDoNotConsumeTheApprovedLanding() {
        Player player = player();
        Location saved = new Location(world, -0.5, 70, 32.5);
        ITarget back = () -> saved;
        AtomicBoolean claimed = new AtomicBoolean();
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> claimed.get());
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));
        claimed.set(true);
        PlayerTeleportEvent plugin = new PlayerTeleportEvent(player, saved, saved,
                PlayerTeleportEvent.TeleportCause.PLUGIN);
        teleport(listener, plugin);
        assertFalse(plugin.isCancelled());
        PlayerTeleportEvent distant = new PlayerTeleportEvent(player, saved, saved.clone().add(80, 0, 0),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, distant);
        assertFalse(distant.isCancelled());
        PlayerTeleportEvent actual = new PlayerTeleportEvent(player, saved, saved.clone().add(1, 0, 0),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, actual);
        assertTrue(actual.isCancelled());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void cancelledWarpCannotExemptALaterBackRelocatedToThatBlock(boolean relocatedWarp) {
        Player player = player();
        Location saved = new Location(world, 15.5, 70, 32.5);
        Location foreign = saved.clone().add(1, 0, 0);
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> location.getBlockX() >= 16);
        assertFalse(listener.shouldBlock(player, foreign::clone));
        Location landing = relocatedWarp ? foreign.clone().add(1, 0, 0) : foreign.clone();
        PlayerTeleportEvent warp = new PlayerTeleportEvent(player, saved, landing,
                PlayerTeleportEvent.TeleportCause.COMMAND);
        listener.identifyLanding(warp);
        warp.setTo(saved);
        warp.setCancelled(true);
        listener.onLanding(warp);

        ITarget back = () -> saved;
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));
        PlayerTeleportEvent actual = new PlayerTeleportEvent(player, saved, foreign.clone(),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, actual);
        assertTrue(actual.isCancelled());

        assertFalse(listener.shouldBlock(player, foreign::clone));
        PlayerTeleportEvent nextWarp = new PlayerTeleportEvent(player, saved, foreign.clone(),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, nextWarp);
        assertFalse(nextWarp.isCancelled());
    }

    @Test
    void cancelledNearbyCommandDoesNotConsumeAnInFlightBack() {
        Player player = player();
        Location saved = new Location(world, 15.5, 70, 32.5);
        ITarget back = () -> saved;
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> location.getBlockX() >= 16);
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));

        PlayerTeleportEvent cancelled = new PlayerTeleportEvent(player, saved, saved.clone().add(1, 10, 0),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        listener.identifyLanding(cancelled);
        cancelled.setCancelled(true);
        listener.onLanding(cancelled);

        PlayerTeleportEvent actual = new PlayerTeleportEvent(player, saved, saved.clone().add(1, 0, 0),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, actual);
        assertTrue(actual.isCancelled());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void nearbyProviderWarpDoesNotRetireADifferentBackRequest(boolean backFirst) {
        Player player = player();
        Location saved = new Location(world, 15.5, 70, 32.5);
        ITarget back = () -> saved;
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> location.getBlockX() >= 16);
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));
        Location nearby = saved.clone().add(2, 0, 0);
        assertFalse(listener.shouldBlock(player, () -> nearby));
        PlayerTeleportEvent warp = new PlayerTeleportEvent(player, saved, nearby,
                PlayerTeleportEvent.TeleportCause.COMMAND);
        PlayerTeleportEvent actual = new PlayerTeleportEvent(player, saved, saved.clone().add(1, 0, 0),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, backFirst ? actual : warp);
        teleport(listener, backFirst ? warp : actual);
        assertFalse(warp.isCancelled());
        assertTrue(actual.isCancelled());
    }

    @ParameterizedTest
    @CsvSource({"true, 2", "false, 2", "true, 0", "false, 0"})
    void aRelocatedWarpCannotConsumeThePendingBack(boolean warpStartedFirst, int distanceFromBack) {
        Player player = player();
        Location saved = new Location(world, 15.5, 70, 32.5);
        ITarget back = () -> saved;
        ITarget warp = () -> saved.clone().subtract(1, 0, 0);
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> location.getBlockX() >= 16);
        if (warpStartedFirst) assertFalse(listener.shouldBlock(player, warp));
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));
        if (!warpStartedFirst) assertFalse(listener.shouldBlock(player, warp));

        Location safeBlock = saved.clone().subtract(distanceFromBack, 0, 0);
        PlayerTeleportEvent movedWarp = new PlayerTeleportEvent(player, saved, safeBlock,
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, movedWarp);
        assertFalse(movedWarp.isCancelled());

        PlayerTeleportEvent movedBack = new PlayerTeleportEvent(player, saved, saved.clone().add(1, 0, 0),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, movedBack);
        assertTrue(movedBack.isCancelled());

        PlayerTeleportEvent later = new PlayerTeleportEvent(player, saved, movedBack.getTo(),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, later);
        assertFalse(later.isCancelled());
    }

    @Test
    void aRelocatedWarpWithDistinctFacingKeepsItsOwnDestination() {
        Player player = player();
        Location saved = new Location(world, 15.5, 70, 32.5, 45, 0);
        Location nearby = new Location(world, 17.5, 70, 32.5, 90, 15);
        ITarget back = () -> saved;
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> location.getBlockX() >= 16);
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));
        assertFalse(listener.shouldBlock(player, () -> nearby));
        PlayerTeleportEvent warp = new PlayerTeleportEvent(player, saved, nearby.clone().add(1, 0, 0),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, warp);
        assertFalse(warp.isCancelled());
        PlayerTeleportEvent actual = new PlayerTeleportEvent(player, saved, saved.clone().add(1, 0, 0),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, actual);
        assertTrue(actual.isCancelled());
    }

    @Test
    void cancellingAnotherProviderRequestAtTheSameBlockKeepsTheOriginalGuard() {
        Player player = player();
        Location saved = new Location(world, 15.5, 70, 32.5);
        ITarget back = () -> saved;
        ITarget other = saved::clone;
        AtomicBoolean claimed = new AtomicBoolean();
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> claimed.get());
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));
        assertFalse(listener.shouldBlock(player, other));
        listener.forgetTarget(player.getUniqueId(), other);

        claimed.set(true);
        PlayerTeleportEvent actual = new PlayerTeleportEvent(player, saved, saved.clone(),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, actual);
        assertTrue(actual.isCancelled());
    }

    @Test
    void failedBackDoesNotBlockANewProviderWarpToTheSameBlock() {
        Player player = player();
        Location saved = new Location(world, 15.5, 70, 32.5);
        ITarget back = () -> saved;
        AtomicBoolean claimed = new AtomicBoolean();
        BackTeleportListener listener = new BackTeleportListener((sender, location) -> true,
                (sender, location) -> claimed.get());
        listener.trackWarmup(player, back, false);
        assertFalse(listener.shouldBlock(player, back));
        claimed.set(true);
        assertFalse(listener.shouldBlock(player, saved::clone));
        PlayerTeleportEvent warp = new PlayerTeleportEvent(player, saved, saved.clone(),
                PlayerTeleportEvent.TeleportCause.COMMAND);
        teleport(listener, warp);
        assertFalse(warp.isCancelled());
    }

    @Test
    void onlyTheOriginalWarmupCanBeBlockedOnce() {
        Player player = player();
        Location destination = new Location(world, 64, 70, 32);
        ITarget back = () -> destination;
        ITarget warp = () -> destination.clone();
        AtomicBoolean claimed = new AtomicBoolean();
        BackTeleportListener listener = new BackTeleportListener(
                (sender, location) -> sender == player && destination.equals(location),
                (sender, location) -> claimed.get());

        listener.trackWarmup(player, back, false);
        claimed.set(true);
        assertFalse(listener.shouldBlock(player, warp));
        assertTrue(listener.shouldBlock(player, back));
        assertFalse(listener.shouldBlock(player, back));

        listener.trackWarmup(player, back, true);
        assertFalse(listener.shouldBlock(player, back));
    }
}
