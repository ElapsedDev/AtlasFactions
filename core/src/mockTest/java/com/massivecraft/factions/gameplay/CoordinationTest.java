package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Conf;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.CoordinationSettings;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.menu.menus.SettingsMenu.FactionSettings;
import com.massivecraft.factions.modules.coordination.Alert;
import com.massivecraft.factions.modules.coordination.Coordination;
import com.massivecraft.factions.modules.coordination.Waypoint;
import com.massivecraft.factions.persist.MemoryFaction;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoordinationTest extends GameplayTest {

    private PlayerMock alice;
    private PlayerMock bob;
    private MemoryFaction faction;
    private Coordination state;
    private Location base;

    @BeforeEach
    void setUp() {
        alice = player("Alice", Permission.CREATE, Permission.MENU, Permission.DEFENSE,
                Permission.ALERT, Permission.ALERTS, Permission.ALERTS_SETTINGS, Permission.PANIC,
                Permission.RALLY, Permission.RALLY_SET, Permission.RALLY_CLEAR, Permission.PING,
                Permission.CHECK, Permission.CHECK_WALLS, Permission.CHECK_BUFFERS, Permission.CHECKS,
                Permission.CHECKS_TOP, Permission.RAID_TIMER);
        faction = (MemoryFaction) create(alice, "Ember");
        state = faction.getCoordination();
        bob = player("Bob", Permission.ALERT, Permission.ALERTS, Permission.PANIC, Permission.ALERTS_SETTINGS,
                Permission.RALLY, Permission.RALLY_SET, Permission.PING, Permission.DEFENSE);
        member(bob).setFaction(faction, false);
        member(bob).setRole(Role.NORMAL);
        base = new Location(alice.getWorld(), -18, 70, 13);
        alice.teleport(base);
        bob.teleport(base.clone().subtract(3, 4, 0));
        messages(alice);
        messages(bob);
    }

    @Test
    void alertChecksContentBeforeCooldownAndOnlyReachesEligibleMembers() {
        PlayerMock outsider = player("Eve", Permission.ALERTS);
        PlayerMock denied = player("Max");
        member(denied).setFaction(faction, false);
        denied.addAttachment(plugin, Permission.ALERTS.node, false);
        dispatch(bob, "alert no");
        dispatch(alice, "alert <red>inject");
        dispatch(alice, "alert &cRed");
        dispatch(alice, "alert #unknown");
        dispatch(alice, "alert " + String.join("", Collections.nCopies(121, "x")));
        assertTrue(history().isEmpty());
        dispatch(alice, "alert Check north now");
        dispatch(alice, "alert spam");
        ticks(2);
        assertEquals(1, history().size());
        assertEquals(alice.getUniqueId(), history().get(0).getActor());
        assertTrue(messages(bob).contains("Check north now"));
        assertFalse(messages(outsider).contains("Check north"));
        assertFalse(messages(denied).contains("Check north"));
        advance(Duration.ofSeconds(15));
        dispatch(alice, "alert #WALLS");
        assertEquals("Check the walls now!", history().get(0).getMessage());
    }

    @Test
    void panicSharesBlockCoordinatesOnlyLiveAndIsIndependentOfRegularAlerts() {
        set("clickable-coordinates", false);
        set("history-limit", 2);
        reload();
        member(bob).toggleSetting(FactionSettings.MUTE_ALERTS);
        dispatch(alice, "alert Hold");
        dispatch(alice, "panic");
        dispatch(alice, "panic");
        dispatch(bob, "panic");
        ticks(2);
        String received = messages(bob);
        assertFalse(received.contains("Hold"));
        assertTrue(received.contains("-18 70 13"), received);
        assertEquals(2, history().size());
        assertEquals(Alert.Kind.PANIC, history().get(0).getKind());
        assertEquals("Bob", history().get(0).getName());
        assertEquals("", history().get(1).getMessage());
        assertNull(state.rally(GameTime.millis()));
        assertNull(state.ping(GameTime.millis()));
        dispatch(alice, "alerts");
        assertTrue(lore(1).contains("Requested help"));
        assertFalse(lore(1).contains("-18"));
        assertFalse(menu().execute(47, null));
        assertFalse(menu().execute(51, null));
    }

    @Test
    void restrictedMembersCannotReceiveAlertsOrFollowHiddenMarkers() {
        Set<String> previous = Conf.permanentFactionMemberDenyCommands;
        try {
            set("compass", true);
            set("clickable-coordinates", false);
            reload();
            member(bob).toggleSetting(FactionSettings.TRACK_COMPASS);
            Location original = base.clone().add(50, 0, 0);
            bob.setCompassTarget(original);
            dispatch(bob, "alerts");
            assertEquals(MenuType.ALERTS, Menu.getMenu(bob).getType());
            dispatch(alice, "alert Hold");
            dispatch(alice, "rally set");
            faction.setPermanent(true);
            Conf.permanentFactionMemberDenyCommands = new HashSet<>(Arrays.asList("/f alerts", "factions rally"));
            ticks(22);
            String received = messages(bob);
            assertFalse(received.contains("Hold") || received.contains("-18 70 13"), received);
            assertEquals(original, bob.getCompassTarget());
            assertNull(Menu.getMenu(bob));
            dispatch(bob, "defense");
            assertFalse(Menu.getMenu(bob).execute(14, null));
            assertFalse(Menu.getMenu(bob).execute(15, null));
        } finally {
            Conf.permanentFactionMemberDenyCommands = previous;
        }
    }

    @Test
    void directCommandsCannotUseTheOtherRootToBypassRestrictions() {
        Set<String> previous = Conf.permanentFactionMemberDenyCommands;
        try {
            set("clickable-coordinates", false);
            reload();
            dispatch(alice, "rally set");
            ticks(2);
            messages(bob);
            faction.setPermanent(true);
            Conf.permanentFactionMemberDenyCommands = new HashSet<>(Arrays.asList(
                    "factions rally", "/f panic", "factions alerts settings"));
            dispatch(bob, "rally");
            assertFalse(messages(bob).contains("-18 70 13"));
            assertTrue(server.getCommandMap().dispatch(bob, "factions panic"));
            assertTrue(history().isEmpty());
            dispatch(bob, "alerts settings");
            assertNull(Menu.getMenu(bob));
            dispatch(alice, "rally clear");
            assertEquals(-18, state.rally(GameTime.millis()).getX());
        } finally {
            Conf.permanentFactionMemberDenyCommands = previous;
        }
    }

    @Test
    void territoryRestrictionsFollowThePlayerAcrossBothCommandRoots() {
        Set<String> previous = Conf.wildernessDenyCommands;
        try {
            Conf.wildernessDenyCommands = new HashSet<>(Arrays.asList("/f rally set", "factions panic"));
            assertTrue(server.getCommandMap().dispatch(alice, "factions rally set"));
            dispatch(alice, "panic");
            assertNull(state.rally(GameTime.millis()));
            assertTrue(history().isEmpty());
            Conf.wildernessDenyCommands = Collections.emptySet();
            dispatch(alice, "panic");
            assertEquals(1, history().size());
        } finally {
            Conf.wildernessDenyCommands = previous;
        }
    }

    @Test
    void malformedSwitchesCannotReenableCustomMessagesOrCoordination() {
        set("custom-messages", false);
        reload();
        CoordinationSettings previous = AtlasConfig.getInstance().getCoordination();
        set("custom-messages", "false");
        reload();
        assertSame(previous, AtlasConfig.getInstance().getCoordination());
        dispatch(alice, "alert secret");
        assertTrue(history().isEmpty());
        set("custom-messages", true);
        set("enabled", "false");
        reload();
        assertSame(previous, AtlasConfig.getInstance().getCoordination());
    }

    @Test
    void mutedPanicDoesNotPromiseDelivery() {
        member(alice).toggleSetting(FactionSettings.MUTE_PANIC);
        member(bob).toggleSetting(FactionSettings.MUTE_PANIC);
        dispatch(alice, "panic");
        ticks(2);
        String feedback = messages(alice);
        assertFalse(feedback.contains("was notified"), feedback);
        assertTrue(feedback.contains("accepted"), feedback);
        assertFalse(messages(bob).contains("needs help"));
        assertEquals(Alert.Kind.PANIC, history().get(0).getKind());
    }

    @Test
    void defaultManualHelpListsAllCoordinationCommands() {
        alice.addAttachment(plugin, Permission.HELP.node, true);
        assertFalse(AtlasConfig.getInstance().getFaction().isAutomaticHelp());
        for (String page : AtlasConfig.getInstance().getFaction().getHelpPages().keySet()) {
            dispatch(alice, "help " + page);
        }
        String help = messages(alice);
        for (String command : Arrays.asList("defense", "alert", "panic", "alerts", "alerts settings",
                "rally", "rally set", "rally clear", "ping")) {
            assertTrue(help.contains("/f " + command + " "), command);
        }
    }

    @Test
    void stockHelpUpgradesOnceAndCustomBooksStayUntouched() {
        Map<String, List<String>> pages = new LinkedHashMap<>();
        AtlasConfig.getInstance().getFaction().getHelpPages().forEach((page, lines) -> {
            if ("10".equals(page)) return;
            List<String> old = new ArrayList<>(lines);
            old.set(0, old.get(0).replace("/10 ", "/9 "));
            old.removeIf(line -> line.startsWith("&b/f check ") || line.startsWith("&b/f checks "));
            pages.put(page, old);
        });
        ConfigurationTestFiles.set(plugin, "factions.yml", "help-settings.custom", pages);
        reload();
        Map<String, List<String>> upgraded = AtlasConfig.getInstance().getFaction().getHelpPages();
        assertEquals(10, upgraded.size());
        assertTrue(upgraded.get("3").stream().anyMatch(line -> line.contains("/f check ")));
        assertTrue(upgraded.get("1").get(0).contains("1/10"));
        assertTrue(upgraded.get("10").stream().anyMatch(line -> line.contains("/f panic ")));
        pages.put("3", Collections.singletonList("Custom help"));
        ConfigurationTestFiles.set(plugin, "factions.yml", "help-settings.custom", pages);
        reload();
        assertEquals(pages, AtlasConfig.getInstance().getFaction().getHelpPages());
    }

    @Test
    void malformedSectionCannotBeReplacedWithEnabledDefaults() {
        set("enabled", false);
        reload();
        CoordinationSettings previous = AtlasConfig.getInstance().getCoordination();
        ConfigurationTestFiles.set(plugin, "factions.yml", "coordination", "disabled");
        reload();
        assertSame(previous, AtlasConfig.getInstance().getCoordination());
        dispatch(alice, "panic");
        assertTrue(history().isEmpty());
    }

    @Test
    void selectionSurvivesMembersAndAltsLeavingDuringOnlineChecks() {
        MemoryFaction changing = (MemoryFaction) Factions.getInstance().createFaction();
        for (boolean alt : new boolean[]{false, true}) {
            for (int i = 0; i < 2; i++) {
                FPlayer leaving = (FPlayer) Proxy.newProxyInstance(FPlayer.class.getClassLoader(),
                        new Class<?>[]{FPlayer.class}, (proxy, method, arguments) -> {
                            switch (method.getName()) {
                                case "hashCode": return System.identityHashCode(proxy);
                                case "equals": return proxy == arguments[0];
                                case "isOnline":
                                    // Force the same interleaving as a leave on another region.
                                    if (alt) changing.removeAltPlayer((FPlayer) proxy);
                                    else changing.removeFPlayer((FPlayer) proxy);
                                    return false;
                                default: throw new AssertionError(method);
                            }
                        });
                if (alt) changing.addAltPlayer(leaving);
                else changing.addFPlayer(leaving);
            }
        }
        assertTrue(changing.getFPlayersWhereOnline(true).isEmpty());
        assertTrue(changing.getFPlayers().isEmpty());
        assertTrue(changing.getAltPlayers().isEmpty());
    }

    @Test
    void deliveryRechecksMembershipPermissionAndSettingsOnTheEntityTick() {
        PlayerMock other = player("Sam", Permission.ALERTS, Permission.RALLY);
        member(other).setFaction(faction, false);
        dispatch(alice, "alert Hold east");
        dispatch(alice, "rally set");
        member(bob).setFaction(Factions.getInstance().createFaction(), false);
        other.addAttachment(plugin, Permission.ALERTS.node, false);
        member(other).toggleSetting(FactionSettings.MUTE_LOCATIONS);
        ticks(2);
        String oldMember = messages(bob);
        String muted = messages(other);
        assertFalse(oldMember.contains("Hold east") || oldMember.contains("-18 70 13"), oldMember);
        assertFalse(muted.contains("Hold east") || muted.contains("-18 70 13"), muted);
        dispatch(bob, "alerts");
        assertEquals("No alerts yet", ChatColor.stripColor(
                Menu.getMenu(bob).getInventory().getItem(22).getItemMeta().getDisplayName()));
    }

    @Test
    void rallyUsesBlockDistanceAndBearingAndNeverCrossesWorldsOrTeleports() {
        dispatch(bob, "rally set");
        assertNull(state.rally(GameTime.millis()));
        dispatch(alice, "rally set");
        Waypoint rally = state.rally(GameTime.millis());
        Location start = bob.getLocation();
        assertEquals("5m E", rally.direction(start));
        assertEquals("5m NW", rally.direction(base.clone().add(3, 0, 4)));
        assertEquals("In " + base.getWorld().getName(),
                rally.direction(new Location(server.addSimpleWorld("other"), 0, 0, 0)));
        dispatch(bob, "rally");
        ticks(2);
        assertEquals(start, bob.getLocation());
        assertSame(rally, state.rally(GameTime.millis()));
        dispatch(alice, "rally clear");
        assertNull(state.rally(GameTime.millis()));
        dispatch(bob, "rally");
        assertTrue(messages(bob).contains("No active rally"));
    }

    @Test
    void pingTemporarilyOverridesRallyAndCompassRestoresAtExpiry() {
        set("compass", true);
        set("rally-seconds", 10);
        set("ping-seconds", 3);
        reload();
        Location original = base.clone().add(90, 0, 0);
        bob.setCompassTarget(original);
        dispatch(alice, "rally set");
        ticks(22);
        assertEquals(original, bob.getCompassTarget());
        member(bob).toggleSetting(FactionSettings.TRACK_COMPASS);
        ticks(20);
        assertEquals(base, bob.getCompassTarget());
        Location ping = base.clone().add(15, 0, 0);
        alice.teleport(ping);
        dispatch(alice, "ping");
        ticks(20);
        assertEquals(ping, bob.getCompassTarget());
        advance(Duration.ofSeconds(2));
        ticks(20);
        assertNull(state.ping(GameTime.millis()));
        assertEquals(base, bob.getCompassTarget());
        advance(Duration.ofSeconds(5));
        ticks(20);
        assertNull(state.rally(GameTime.millis()));
        assertEquals(original, bob.getCompassTarget());
    }

    @Test
    void markerLifetimeAndCooldownBoundariesAreIndependent() {
        long now = GameTime.millis();
        dispatch(alice, "rally set");
        dispatch(alice, "ping");
        Waypoint first = state.ping(now);
        advance(Duration.ofMillis(9999));
        alice.teleport(base.clone().add(10, 0, 0));
        dispatch(alice, "ping");
        assertSame(first, state.ping(GameTime.millis()));
        advance(Duration.ofMillis(1));
        dispatch(alice, "ping");
        assertEquals(-8, state.ping(GameTime.millis()).getX());
        dispatch(alice, "rally set");
        assertEquals(-18, state.rally(GameTime.millis()).getX());
        assertNull(state.ping(now + 25000));
        assertEquals(-18, state.rally(now + 299999).getX());
        assertNull(state.rally(now + 300000));
    }

    @Test
    void dashboardShowsCurrentStateAndUsesGuardedCommandRoutes() {
        dispatch(alice, "menu");
        click(31);
        assertEquals(MenuType.DEFENSE, menu().getType());
        assertTrue(lore(10).contains("15 Min"));
        assertTrue(lore(11).contains("30 Min"));
        assertTrue(lore(13).contains("Inactive"));
        assertTrue(lore(14).contains("No active rally"));
        Faction attacker = Factions.getInstance().createFaction();
        attacker.setTag("Sky");
        faction.startRaidTimer(attacker);
        faction.setShieldActive(true);
        dispatch(alice, "alert Check east");
        click(22);
        assertTrue(lore(13).contains("Sky"));
        assertTrue(title(12).contains("Active"));
        assertTrue(lore(14).contains("-18 70 13"));
        assertTrue(lore(15).contains("Check east"));
        assertTrue(lore(15).contains("Alice"));
        click(15);
        assertEquals(MenuType.ALERTS, menu().getType());
        assertTrue(lore(0).contains("Check east"));
        click(49);
        click(16);
        assertEquals(MenuType.ALERT_SETTINGS, menu().getType());
        click(10);
        assertTrue(member(alice).getSetting(FactionSettings.MUTE_ALERTS));
        assertTrue(title(10).contains("Disabled"));
        assertFalse(menu().execute(16, null));
        click(22);
        click(19);
        assertEquals(MenuType.CHECK_HISTORY, menu().getType());
    }

    @Test
    void pendingClicksRecheckPermissionsAndFeatureSwitches() {
        dispatch(alice, "defense");
        assertTrue(menu().execute(22, null));
        alice.addAttachment(plugin, Permission.RALLY_SET.node, false);
        ticks(2);
        assertNull(state.rally(GameTime.millis()));
        assertFalse(menu().execute(22, null));
        click(16);
        assertTrue(menu().execute(11, null));
        set("enabled", false);
        reload();
        ticks(2);
        assertFalse(member(alice).getSetting(FactionSettings.MUTE_PANIC));
        assertNull(menu());
        dispatch(alice, "alerts settings");
        dispatch(alice, "ping");
        dispatch(alice, "alert blocked");
        assertNull(state.ping(GameTime.millis()));
        assertTrue(history().isEmpty());
        assertNull(menu());
    }

    @Test
    void titleAndSoundPreferencesLeaveTheChatMessageIntact() {
        set("alert-sound", "block.note_block.pling");
        reload();
        member(bob).toggleSetting(FactionSettings.MUTE_TITLES);
        member(bob).toggleSetting(FactionSettings.MUTE_SOUNDS);
        int aliceSounds = alice.getHeardSounds().size();
        int bobSounds = bob.getHeardSounds().size();
        dispatch(alice, "alert Check west");
        ticks(2);
        assertEquals("Faction alert", ChatColor.stripColor(alice.nextTitle()));
        assertEquals(aliceSounds + 1, alice.getHeardSounds().size());
        assertNull(bob.nextTitle());
        assertEquals(bobSounds, bob.getHeardSounds().size());
        assertTrue(messages(bob).contains("Check west"));
    }

    @Test
    void historyUsesConfiguredPagesAndAccessIsRevokedOnReload() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.stats.rows", 2);
        ConfigurationTestFiles.set(plugin, "menus.yml", "dashboard.defense.buttons.alerts.slot", 8);
        set("commands.alert.cooldown-seconds", 0);
        reload();
        for (int i = 1; i <= 10; i++) dispatch(alice, "alert Entry " + i);
        dispatch(alice, "defense");
        assertTrue(lore(8).contains("Entry 10"));
        click(8);
        assertEquals(18, menu().getInventory().getSize());
        assertTrue(lore(0).contains("Entry 10"));
        click(17);
        assertTrue(lore(0).contains("Entry 1"));
        assertFalse(menu().execute(17, null));
        click(9);
        assertTrue(lore(0).contains("Entry 10"));
        set("commands.alerts.enabled", false);
        reload();
        menu().menuUpdate().run();
        assertNull(menu());
        dispatch(alice, "alert Disabled");
        dispatch(alice, "panic");
        assertEquals(10, history().size());
        dispatch(alice, "defense");
        assertFalse(menu().execute(8, null));
    }

    @Test
    void anOwnerCanRemoveBundledPresetsAndDisableCustomText() {
        set("custom-messages", false);
        set("presets.walls", null);
        set("presets.defend", "Protect the south");
        reload();
        dispatch(alice, "alert #walls");
        assertTrue(history().isEmpty());
        dispatch(alice, "alert #defend");
        assertEquals("Protect the south", history().get(0).getMessage());
    }

    @Test
    void shutdownRestoresCompassBeforeScheduledTasksAreCancelled() {
        set("compass", true);
        reload();
        member(bob).toggleSetting(FactionSettings.TRACK_COMPASS);
        Location original = base.clone().add(50, 0, 0);
        bob.setCompassTarget(original);
        dispatch(alice, "rally set");
        ticks(22);
        assertEquals(base, bob.getCompassTarget());
        server.getPluginManager().disablePlugin(plugin);
        assertEquals(original, bob.getCompassTarget());
    }

    @Test
    void aRegionSchedulerCannotLeaveACompassOverrideBehindOnDisable() throws ReflectiveOperationException {
        TaskScheduler scheduler = plugin.getTaskScheduler();
        Field field = FactionsPlugin.class.getDeclaredField("taskScheduler");
        field.setAccessible(true);
        field.set(plugin, Proxy.newProxyInstance(TaskScheduler.class.getClassLoader(),
                new Class<?>[]{TaskScheduler.class}, (proxy, method, args) -> {
                    if (method.getName().equals("ownsEntitiesOnShutdown")
                            || method.getName().equals("isOwnedByCurrentThread")) return false;
                    return method.invoke(scheduler, args);
                }));
        try {
            set("compass", true);
            reload();
            member(bob).toggleSetting(FactionSettings.TRACK_COMPASS);
            Location original = base.clone().add(50, 0, 0);
            bob.setCompassTarget(original);
            dispatch(alice, "rally set");
            ticks(22);
            assertTrue(state.rally(GameTime.millis()).sameWorld(base));
            assertTrue(AtlasConfig.getInstance().getCoordination().isActionBar());
            assertFalse(AtlasConfig.getInstance().getCoordination().isCompass());
            dispatch(alice, "alerts settings");
            assertFalse(menu().execute(16, null));
            server.getPluginManager().disablePlugin(plugin);
            assertEquals(original, bob.getCompassTarget());
        } finally {
            field.set(plugin, scheduler);
        }
    }

    @Test
    void compassRespectsExternalTargetsAndRestoresOnLossOfAccess() {
        set("compass", true);
        reload();
        member(bob).toggleSetting(FactionSettings.TRACK_COMPASS);
        Location original = base.clone().add(50, 0, 0);
        bob.setCompassTarget(original);
        dispatch(alice, "rally set");
        ticks(22);
        assertEquals(base, bob.getCompassTarget());
        Location external = original.clone().add(50, 0, 0);
        bob.setCompassTarget(external);
        ticks(20);
        dispatch(alice, "rally clear");
        ticks(20);
        assertEquals(external, bob.getCompassTarget());
        dispatch(alice, "ping");
        ticks(20);
        assertEquals(base, bob.getCompassTarget());
        bob.addAttachment(plugin, Permission.RALLY.node, false);
        ticks(20);
        assertEquals(external, bob.getCompassTarget());
    }

    @Test
    void altAccessAndNotificationPreferencesApplyToNewAndPendingEvents() {
        member(bob).setAlt(true);
        dispatch(bob, "alerts");
        assertNull(Menu.getMenu(bob));
        dispatch(alice, "alert Before");
        ticks(2);
        assertFalse(messages(bob).contains("Before"));
        set("include-alts", true);
        reload();
        dispatch(bob, "alerts");
        assertEquals(MenuType.ALERTS, Menu.getMenu(bob).getType());
        member(bob).toggleSetting(FactionSettings.MUTE_PANIC);
        advance(Duration.ofSeconds(15));
        dispatch(alice, "alert After");
        dispatch(alice, "panic");
        ticks(2);
        String received = messages(bob);
        assertTrue(received.contains("After"), received);
        assertFalse(received.contains("needs help"), received);
    }

    @Test
    void reloadHonorsPresetsRolesAndParentTogglesAndRejectsInvalidRulesAtomically() {
        set("commands.alert.role", "normal");
        set("custom-messages", false);
        set("presets.home", "Return now");
        set("commands.rally.enabled", false);
        reload();
        dispatch(bob, "alert custom");
        dispatch(bob, "alert #home");
        assertEquals("Return now", history().get(0).getMessage());
        dispatch(alice, "rally set");
        dispatch(alice, "ping");
        assertNull(state.rally(GameTime.millis()));
        assertNull(state.ping(GameTime.millis()));
        CoordinationSettings previous = AtlasConfig.getInstance().getCoordination();
        set("commands.alert.role", "unknown");
        set("enabled", false);
        reload();
        assertSame(previous, AtlasConfig.getInstance().getCoordination());
    }

    private void set(String path, Object value) {
        ConfigurationTestFiles.set(plugin, "factions.yml", "coordination." + path, value);
    }

    private void reload() {
        AtlasConfig.getInstance().reload();
    }

    private List<Alert> history() {
        return state.history(Alert.MAX_HISTORY);
    }

    private Menu menu() {
        return Menu.getMenu(alice);
    }

    private void click(int slot) {
        assertTrue(menu().execute(slot, null), "slot " + slot);
        ticks(2);
    }

    private String title(int slot) {
        return ChatColor.stripColor(menu().getInventory().getItem(slot).getItemMeta().getDisplayName());
    }

    private String lore(int slot) {
        return ChatColor.stripColor(String.join(" ", menu().getInventory().getItem(slot).getItemMeta().getLore()));
    }
}
