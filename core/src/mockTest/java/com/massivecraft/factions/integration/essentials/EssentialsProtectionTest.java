package com.massivecraft.factions.integration.essentials;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.databases.MiscData;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.Location;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.PluginCommandUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EssentialsProtectionTest extends GameplayTest {

    private PlayerMock owner;
    private Location claimed;
    private Location home;
    private Location back;
    private boolean refuseDeletion;
    private boolean arguments;
    private boolean canTargetOthers;
    private BiPredicate<Player, Location> takeRequest;
    private BiPredicate<Player, Location> blocked;
    private BukkitEssentialsIntegration hook;

    @BeforeEach
    void setUp() {
        owner = player("Bob");
        Faction other = create(player("Alice", Permission.CREATE), "Ember");
        claimed = new Location(owner.getWorld(), 320, 70, 320);
        Board.getInstance().setFactionAt(other, new FLocation(claimed));
        home = claimed.clone();
        back = claimed.clone();
        hook = new BukkitEssentialsIntegration(plugin, new BukkitEssentials() {
            @Override
            public Collection<EssentialsHome> getOnlineHomes() {
                return home == null || !owner.isOnline() ? Collections.emptyList()
                        : Collections.singletonList(new EssentialsHome(owner.getUniqueId(), "camp", home));
            }

            @Override
            public boolean deleteHome(UUID ownerId, String name) {
                assertEquals(owner.getUniqueId(), ownerId);
                assertEquals("camp", name);
                if (refuseDeletion) return false;
                home = null;
                return true;
            }

            @Override
            public Listener createBackListener(BiPredicate<Player, Location> request, BiPredicate<Player, Location> guard) {
                takeRequest = request;
                blocked = guard;
                return null;
            }

            @Override
            public Location getBackLocation(Player player, boolean hasArguments) {
                arguments = hasArguments;
                if (hasArguments && canTargetOthers) return null;
                return back;
            }
        });
    }

    @AfterEach
    void closeHook() {
        if (hook != null) hook.close();
    }

    private void scan() {
        hook.run();
        ticks(1);
    }

    private void expireHome() {
        scan();
        assertNotNull(MiscData.getHomeDetectedAt(owner.getUniqueId(), "camp"));
        advance(Duration.ofMinutes(2));
    }

    @Test
    void aHomeMovedAfterTheScanSurvivesTheQueuedCheck() {
        expireHome();
        hook.run();
        home = claimed.clone().add(32, 0, 0);
        ticks(1);
        assertEquals(claimed.clone().add(32, 0, 0), home);
    }

    @Test
    void movingInsideTheClaimRestartsTheGracePeriod() {
        expireHome();
        home = claimed.clone().add(1, 0, 0);
        scan();
        assertNotNull(home);
        advance(Duration.ofMinutes(2));
        scan();
        assertNull(home);
        assertNull(MiscData.getHomeDetectedAt(owner.getUniqueId(), "camp"));
    }

    @Test
    void aRemovedAndRecreatedHomeDoesNotInheritTheOldDeadline() {
        expireHome();
        home = null;
        scan();
        home = claimed.clone();
        scan();
        assertNotNull(home);
    }

    @Test
    void disablingProtectionBeforeTheQueuedCheckPreventsDeletion() {
        expireHome();
        hook.run();
        ConfigurationTestFiles.set(plugin, "factions.yml", "anti-sethome.enabled", false);
        AtlasConfig.getInstance().reload();
        ticks(1);
        assertEquals(claimed, home);
    }

    @Test
    void unchangedHomeIsRetriedWhenTheProviderRefusesDeletion() {
        expireHome();
        Long detectedAt = MiscData.getHomeDetectedAt(owner.getUniqueId(), "camp");
        refuseDeletion = true;
        scan();
        assertEquals(claimed, home);
        assertEquals(detectedAt, MiscData.getHomeDetectedAt(owner.getUniqueId(), "camp"));
        refuseDeletion = false;
        scan();
        assertNull(home);
    }

    @Test
    void aSupersededScanCannotValidateASavedNameOnlyTimestamp() {
        MiscData.markHome(owner.getUniqueId(), "camp", 1L);
        hook.run();
        scan();
        assertEquals(claimed, home);
        assertTrue(MiscData.getHomeDetectedAt(owner.getUniqueId(), "camp") > 1L);
    }

    @Test
    void offlineScanDoesNotExtendTheLifetimeOfAnUnchangedHome() {
        scan();
        assertTrue(owner.disconnect());
        advance(Duration.ofMinutes(2));
        scan();
        assertEquals(claimed, home);
        assertTrue(owner.reconnect());
        scan();
        assertNull(home);
    }

    @Test
    void disconnectWhileTheRegionCheckIsQueuedKeepsTheVerifiedDeadline() {
        expireHome();
        hook.run();
        assertTrue(owner.disconnect());
        ticks(1);
        assertEquals(claimed, home);
        assertTrue(owner.reconnect());
        scan();
        assertNull(home);
    }

    @Test
    void movedHomeGetsItsOwnDeadlineAfterReconnecting() {
        expireHome();
        assertTrue(owner.disconnect());
        scan();
        home = claimed.clone().add(1, 0, 0);
        assertTrue(owner.reconnect());
        scan();
        assertNotNull(home);
        advance(Duration.ofMinutes(2));
        scan();
        assertNull(home);
    }

    private void registerBack(String owner) {
        PluginCommand command = PluginCommandUtils.createPluginCommand("back", MockBukkit.createMockPlugin(owner));
        command.setAliases(Arrays.asList("eback", "return", "ereturn"));
        server.getCommandMap().register(owner.toLowerCase(Locale.ROOT), command);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/eback", "/RETURN", "/ereturn", "/essentials:back", "/essentials:eback"})
    void registeredEssentialsAliasesCheckThePersonalDestination(String label) {
        registerBack("Essentials");
        assertTrue(command(label).isCancelled());
        assertFalse(arguments);
        command(label + " Bob");
        assertTrue(arguments);
    }

    @Test
    void targetingAnotherPlayerDoesNotCheckTheSendersReturnPoint() {
        registerBack("Essentials");
        canTargetOthers = true;
        assertFalse(command("/back Alice").isCancelled());
        assertFalse(takeRequest.test(server.getPlayer("Alice"), back));
        assertCommandTeleportAllowed();
        ticks(1);
        assertFalse(takeRequest.test(owner, back));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/back Bob", "/essentials:back   bOB", "/return Bob extra"})
    void targetingYourselfStillChecksTheDestinationWithOthersPermission(String message) {
        registerBack("Essentials");
        canTargetOthers = true;
        assertTrue(command(message).isCancelled());

        back = claimed.clone().add(32, 0, 0);
        assertFalse(command(message).isCancelled());
        assertTrue(takeRequest.test(owner, back.clone()));
    }

    @Test
    void partialNameResolvedToTheSenderStillHasAPersonalWarmup() {
        registerBack("Essentials");
        canTargetOthers = true;
        back = claimed.clone().add(32, 0, 0);
        assertFalse(command("/back Bo").isCancelled());
        assertFalse(takeRequest.test(server.getPlayer("Alice"), back));
        assertTrue(takeRequest.test(owner, back));
    }

    @Test
    void unresolvedLabelsAndOtherEssentialsCommandsAreIgnored() {
        assertFalse(command("/eback").isCancelled());
        assertFalse(command("/back").isCancelled());
        registerBack("Essentials");
        assertFalse(command("/backpack").isCancelled());
        assertTrue(command(" /BACK home ").isCancelled());
    }

    @Test
    void aDifferentPluginsBackCommandIsLeftAlone() {
        registerBack("Travel");
        registerBack("Essentials");
        assertFalse(command("/back").isCancelled());
        assertFalse(command("/travel:back").isCancelled());
        assertTrue(command("/essentials:back").isCancelled());
    }

    @Test
    void onlyTheProviderCanKeepABackRequestAcrossTicks() {
        registerBack("Essentials");
        back = claimed.clone().add(32, 0, 0);
        assertFalse(command("/back").isCancelled());
        assertFalse(takeRequest.test(owner, claimed));
        assertTrue(takeRequest.test(owner, back.clone()));
        ticks(100);
        Board.getInstance().setFactionAt(Board.getInstance().getFactionAt(new FLocation(claimed)), new FLocation(back));
        assertTrue(blocked.test(owner, back));
        assertFalse(takeRequest.test(owner, back));
    }

    @Test
    void unhandledBackCannotBlockASubsequentWarpToTheSameBlock() {
        registerBack("Essentials");
        back = claimed.clone().add(32, 0, 0);
        assertFalse(command("/back").isCancelled());
        ticks(1);
        Board.getInstance().setFactionAt(Board.getInstance().getFactionAt(new FLocation(claimed)), new FLocation(back));
        PlayerTeleportEvent warp = new PlayerTeleportEvent(owner, owner.getLocation(), back,
                PlayerTeleportEvent.TeleportCause.COMMAND);
        server.getPluginManager().callEvent(warp);
        assertFalse(warp.isCancelled());
    }

    @Test
    void anImmediateBackRechecksTheClaimAtTeleportTime() {
        registerBack("Essentials");
        back = claimed.clone().add(32, 0, 0);
        assertFalse(command("/back").isCancelled());
        Board.getInstance().setFactionAt(Board.getInstance().getFactionAt(new FLocation(claimed)), new FLocation(back));
        PlayerTeleportEvent teleport = new PlayerTeleportEvent(owner, owner.getLocation(), back,
                PlayerTeleportEvent.TeleportCause.COMMAND);
        server.getPluginManager().callEvent(teleport);
        assertTrue(teleport.isCancelled());
    }

    @Test
    void cancelledBackDoesNotBlockAnUnrelatedCommandTeleport() {
        registerBack("Essentials");
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(owner, "/back");
        event.setCancelled(true);
        server.getPluginManager().callEvent(event);
        assertCommandTeleportAllowed();
    }

    @Test
    void unsuccessfulBackDoesNotConsumeTheNextWarp() {
        registerBack("Essentials");
        back = null;
        command("/back");
        command("/warp arena");
        assertCommandTeleportAllowed();
    }

    @Test
    void onlyBackIntoForeignTerritoryIsBlocked() {
        registerBack("Essentials");
        assertTrue(command("/back").isCancelled());
        back = claimed.clone().add(32, 0, 0);
        assertFalse(command("/back").isCancelled());
        assertFalse(command("/backpack").isCancelled());
    }

    private PlayerCommandPreprocessEvent command(String message) {
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(owner, message);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private void assertCommandTeleportAllowed() {
        PlayerTeleportEvent teleport = new PlayerTeleportEvent(owner, owner.getLocation(), claimed,
                PlayerTeleportEvent.TeleportCause.COMMAND);
        server.getPluginManager().callEvent(teleport);
        assertFalse(teleport.isCancelled());
    }
}
