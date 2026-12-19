package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.integration.economy.EconomyIntegration;
import com.massivecraft.factions.integration.essentials.BukkitEssentials;
import com.massivecraft.factions.integration.essentials.EssentialsHook;
import com.massivecraft.factions.listeners.FactionsChatListener;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.menus.FactionUpgradeMenu;
import com.massivecraft.factions.menu.menus.FactionWarpMenu;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.structure.FactionWarp;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerkWarpTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;
    private int base;
    private double balance;
    private int withdrawals;
    private boolean declinePayment;
    private boolean declineRefund;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE, Permission.SETWARP, Permission.WARP, Permission.HOME,
                Permission.PERKS, Permission.PERKS_MANAGE);
        faction = create(leader, "Ember");
        Board.getInstance().setFactionAt(faction, new FLocation(leader));
        base = faction.getUpgrade(UpgradeType.WARPS).getExpansion();
        set("enabled", true);
        set("perks.enabled", true);
        set("perks.slots", List.of(2));
        set("perks.change-cooldown-seconds", 0);
        set("perks.entries", List.of(
                Map.of("id", "more", "name", "More", "category", "Utility", "minimum-level", 0,
                        "effect", "warps", "bonus", 2),
                Map.of("id", "instant", "name", "Instant", "category", "Utility", "minimum-level", 0,
                        "effect", "travel", "bonus", 100)));
        AtlasConfig.getInstance().reload();
        dispatch(leader, "perks activate more");
        assertEquals(base + 2, faction.getUpgrade(UpgradeType.WARPS).getExpansion(), () -> messages(leader));
    }

    private void set(String key, Object value) {
        ConfigurationTestFiles.set(plugin, "factions.yml", "progression." + key, value);
    }

    private void addWarps(int count) {
        for (int i = 0; i < count; i++) dispatch(leader, "setwarp camp" + i);
        assertEquals(count, faction.getWarps().size(), () -> messages(leader));
    }

    @Test
    void allBonusWarpsRemainReachableAcrossPagesAndRefreshDropsStaleButtons() {
        addWarps(base + 2);
        FactionWarpMenu menu = new FactionWarpMenu(leader);
        int next = menu.getInventory().getSize() - 1;
        assertTrue(title(menu, 11).contains("camp0"));
        assertTrue(menu.execute(next, null));
        assertTrue(title(menu, 11).contains("camp3"));
        assertTrue(menu.execute(next, null));
        assertTrue(title(menu, 12).contains("camp9"));
        assertFalse(menu.execute(next, null));
        assertFalse(menu.execute(13, null));
        assertTrue(menu.execute(0, null));
        for (int i = 1; i < base + 2; i++) faction.removeWarp("camp" + i);
        menu.init();
        assertTrue(title(menu, 11).contains("camp0"));
        assertFalse(menu.execute(0, null));
        assertFalse(menu.execute(next, null));
        assertFalse(menu.execute(12, null));
    }

    @Test
    void compactLayoutKeepsNavigationReachableEvenWhenBothCornersAreConfigured() {
        addWarps(8);
        ConfigurationTestFiles.set(plugin, "menus.yml", "warp-settings.warp-menu.rows", 1);
        ConfigurationTestFiles.set(plugin, "menus.yml", "warp-settings.warp-menu.slots", List.of(0, 8, 8, -1, 9));
        AtlasConfig.getInstance().reload();
        FactionWarpMenu menu = new FactionWarpMenu(leader);
        assertTrue(title(menu, 1).contains("camp0"));
        assertTrue(menu.execute(8, null));
        assertTrue(title(menu, 1).contains("camp7"));
        assertFalse(menu.execute(8, null));
        assertTrue(menu.execute(0, null));
        assertTrue(title(menu, 7).contains("camp6"));
    }

    private String title(FactionWarpMenu menu, int slot) {
        return menu.getInventory().getItem(slot).getItemMeta().getDisplayName();
    }

    @Test
    void instantPasswordWarpLeavesAsyncChatBeforeTeleporting() throws Exception {
        dispatch(leader, "perks activate instant");
        dispatch(leader, "setwarp vault pass");
        Location destination = leader.getLocation();
        Location start = destination.clone().add(3, 0, 0);
        leader.teleport(start);
        submitPassword("pass");
        assertEquals(start, leader.getLocation(), "Chat must not teleport the player on the calling thread");
        ticks(2);
        assertEquals(destination, leader.getLocation());
        assertFalse(member(leader).isEnteringPassword());
    }

    private void submitPassword(String attempt) throws Exception {
        member(leader).setEnteringPassword(true, "vault");
        reply(attempt);
    }

    private void reply(String attempt) throws Exception {
        FactionsChatListener listener = new FactionsChatListener();
        AsyncPlayerChatEvent input = new AsyncPlayerChatEvent(true, leader, attempt, new HashSet<>());
        CompletableFuture.runAsync(() -> listener.onPlayerEarlyChat(input)).get(5, TimeUnit.SECONDS);
        assertTrue(input.isCancelled());
    }

    private void clickFirstWarp() {
        dispatch(leader, "warp");
        assertTrue(Menu.getMenu(leader) instanceof FactionWarpMenu);
        InventoryClickEvent event = new InventoryClickEvent(leader.getOpenInventory(),
                InventoryType.SlotType.CONTAINER, 11, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }

    @Test
    void retryingTheSameWarpGetsItsOwnTimeoutAndKeepsTheReplyPrivate() throws Exception {
        dispatch(leader, "perks activate instant");
        dispatch(leader, "setwarp vault pass");
        Location destination = leader.getLocation();
        leader.teleport(destination.clone().add(3, 0, 0));
        clickFirstWarp();
        reply("wrong");
        ticks(50);
        assertFalse(member(leader).isEnteringPassword());
        clickFirstWarp();
        ticks(51);
        assertTrue(member(leader).isEnteringPassword(), "The previous timeout cancelled the second prompt");
        reply("pass");
        ticks(2);
        assertEquals(destination, leader.getLocation());
        assertFalse(member(leader).isEnteringPassword());

        clickFirstWarp();
        ticks(101);
        assertFalse(member(leader).isEnteringPassword(), "An unanswered prompt must still expire");
    }

    @Test
    void replyReceivedBeforeExpiryIsProcessedEvenIfTheTimeoutRunsFirst() throws Exception {
        dispatch(leader, "perks activate instant");
        dispatch(leader, "setwarp vault pass");
        Location destination = leader.getLocation();
        leader.teleport(destination.clone().add(3, 0, 0));
        clickFirstWarp();
        ticks(99);
        reply("pass");
        ticks(2);
        assertEquals(destination, leader.getLocation());
        assertFalse(member(leader).isEnteringPassword());
    }

    @Test
    void passwordPromptStaysPrivateIfTheWarpChangesBeforeTheReply() throws Exception {
        dispatch(leader, "perks activate instant");
        dispatch(leader, "setwarp vault pass");
        Location start = leader.getLocation().clone().add(3, 0, 0);
        leader.teleport(start);
        clickFirstWarp();
        FactionWarp original = faction.getWarp("vault");
        faction.setWarp("vault", new FactionWarp("vault", start.clone().add(4, 0, 0), "pass", original.getIcon()));
        reply("pass");
        ticks(2);
        assertEquals(start, leader.getLocation());
        assertFalse(member(leader).isEnteringPassword());
    }

    @Test
    void leavingDuringAPromptStillConsumesTheReplyAndLoggingOutClearsIt() throws Exception {
        dispatch(leader, "setwarp vault pass");
        clickFirstWarp();
        member(leader).setFaction(Factions.getInstance().getNone(), false);
        reply("pass");
        ticks(2);
        assertFalse(member(leader).isEnteringPassword());
        assertFalse(member(leader).isWarmingUp());
        member(leader).setEnteringPassword(true, "vault");
        plugin.clearPlayerRuntimeState(member(leader));
        assertFalse(member(leader).isEnteringPassword());
    }

    @Test
    void aQueuedReplyCannotConsumeANewPromptForTheSameWarp() throws Exception {
        dispatch(leader, "perks activate instant");
        dispatch(leader, "setwarp vault pass");
        Location start = leader.getLocation().clone().add(3, 0, 0);
        leader.teleport(start);
        clickFirstWarp();
        reply("pass");
        clickFirstWarp();
        ticks(2);
        assertTrue(member(leader).isEnteringPassword());
        assertEquals(start, leader.getLocation());
    }

    @Test
    void queuedPasswordCannotAuthorizeAReplacementWarpOrAnIncorrectPassword() throws Exception {
        dispatch(leader, "perks activate instant");
        dispatch(leader, "setwarp vault pass");
        Location start = leader.getLocation().clone().add(3, 0, 0);
        leader.teleport(start);
        submitPassword("wrong");
        ticks(2);
        assertEquals(start, leader.getLocation());
        assertFalse(member(leader).isEnteringPassword());

        submitPassword("pass");
        FactionWarp original = faction.getWarp("vault");
        faction.setWarp("vault", new FactionWarp("vault", start.clone().add(4, 0, 0), "pass", original.getIcon()));
        ticks(2);
        assertEquals(start, leader.getLocation());
        assertFalse(member(leader).isEnteringPassword());
    }

    @Test
    void removingAWarpDuringThePasswordWarmupCancelsTravel() throws Exception {
        dispatch(leader, "setwarp vault pass");
        Location start = leader.getLocation().clone().add(3, 0, 0);
        leader.teleport(start);
        submitPassword("pass");
        ticks(2);
        assertTrue(member(leader).isWarmingUp());
        dispatch(leader, "delwarp vault");
        ticks((int) AtlasConfig.getInstance().getFaction().getFactionWarpWarmup() * 20);
        assertFalse(member(leader).isWarmingUp());
        assertEquals(start, leader.getLocation());
    }

    @Test
    void losingBonusPreservesDestinationsButBlocksReplacementUntilBackAtCapacity() {
        addWarps(base + 2);
        FactionWarp extra = faction.getWarp("camp11");
        dispatch(leader, "perks reset");
        assertEquals(base, faction.getUpgrade(UpgradeType.WARPS).getExpansion());
        dispatch(leader, "setwarp camp11 changed");
        assertSame(extra, faction.getWarp("camp11"));
        dispatch(leader, "setwarp another");
        assertFalse(faction.isWarp("another"));
        leader.teleport(extra.getLocation().clone().add(3, 0, 0));
        dispatch(leader, "warp camp11");
        ticks((int) AtlasConfig.getInstance().getFaction().getFactionWarpWarmup() * 20);
        assertEquals(extra.getLocation(), leader.getLocation());
        dispatch(leader, "delwarp camp0");
        dispatch(leader, "delwarp camp1");
        dispatch(leader, "setwarp camp11 changed");
        assertNotSame(extra, faction.getWarp("camp11"));
        assertTrue(faction.isWarpPassword("camp11", "changed"));
        assertEquals(base, faction.getWarps().size());
    }

    private void withPaidWarp(Runnable scenario) throws ReflectiveOperationException {
        ConfigurationTestFiles.set(plugin, "menus.yml", "warp-settings.cost.enabled", true);
        ConfigurationTestFiles.set(plugin, "menus.yml", "warp-settings.cost.activate", 20.0);
        ConfigurationTestFiles.set(plugin, "menus.yml", "warp-settings.warm-up", 1);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "setwarp farm");
        leader.teleport(leader.getLocation().clone().add(3, 0, 0));
        balance = 50;
        EconomyIntegration economy = (EconomyIntegration) Proxy.newProxyInstance(
                EconomyIntegration.class.getClassLoader(), new Class<?>[]{EconomyIntegration.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "hasAtLeast":
                            return balance >= (double) args[1];
                        case "modifyMoney":
                            assertSame(member(leader), args[0]);
                            double delta = (double) args[1];
                            if (delta < 0) {
                                if (declinePayment || balance < -delta) return false;
                                withdrawals++;
                            } else if (declineRefund) {
                                return false;
                            }
                            balance += delta;
                            return true;
                        default:
                            throw new AssertionError(method.getName());
                    }
                });
        withIntegration(EconomyHook.class, economy, scenario);
    }

    private void withIntegration(Class<?> hook, Object provider, Runnable scenario) throws ReflectiveOperationException {
        Field instance = hook.getDeclaredField("instance");
        instance.setAccessible(true);
        Object previous = instance.get(null);
        try {
            instance.set(null, provider);
            scenario.run();
        } finally {
            instance.set(null, previous);
        }
    }

    @Test
    void removedWarpAndInterruptedWarmupNeverChargeThePlayer() throws ReflectiveOperationException {
        withPaidWarp(() -> {
            Location start = leader.getLocation();
            clickFirstWarp();
            assertTrue(member(leader).isWarmingUp());
            faction.removeWarp("farm");
            ticks(21);
            assertEquals(start, leader.getLocation());
            assertEquals(50, balance);
            dispatch(leader, "setwarp farm");
            clickFirstWarp();
            member(leader).clearWarmup();
            ticks(21);
            assertEquals(0, withdrawals);
        });
    }

    private void cancelTeleports() {
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void cancel(PlayerTeleportEvent event) {
                if (event.getPlayer() == leader) event.setCancelled(true);
            }
        }, plugin);
    }

    @Test
    void declinedRefundNotifiesThePlayerAndDoesNotRepeatTheWithdrawal() throws ReflectiveOperationException {
        withPaidWarp(() -> {
            cancelTeleports();
            declineRefund = true;
            clickFirstWarp();
            ticks(41);
            assertEquals(1, withdrawals);
            assertEquals(30, balance);
            assertTrue(messages(leader).contains("Warp refund failed"));
        });
    }

    @Test
    void cancelledTeleportRefundsTheFee() throws ReflectiveOperationException {
        withPaidWarp(() -> {
            Location start = leader.getLocation();
            cancelTeleports();
            clickFirstWarp();
            ticks(21);
            assertEquals(start, leader.getLocation());
            assertEquals(1, withdrawals);
            assertEquals(50, balance);
        });
    }

    @Test
    void instantTravelStillWithdrawsTheConfiguredMenuFeeOnce() throws ReflectiveOperationException {
        withPaidWarp(() -> {
            dispatch(leader, "perks activate instant");
            clickFirstWarp();
            assertEquals(faction.getWarp("farm").getLocation(), leader.getLocation());
            assertFalse(member(leader).isWarmingUp());
            assertEquals(30, balance);
            assertEquals(1, withdrawals);
        });
    }

    @Test
    void paymentMustSucceedAtTravelTimeAndRepeatedClicksOnlyPayOnce() throws ReflectiveOperationException {
        withPaidWarp(() -> {
            Location start = leader.getLocation();
            clickFirstWarp();
            declinePayment = true;
            ticks(21);
            assertEquals(start, leader.getLocation());
            assertEquals(50, balance);
            declinePayment = false;
            clickFirstWarp();
            clickFirstWarp();
            ticks(21);
            assertEquals(faction.getWarp("farm").getLocation(), leader.getLocation());
            assertEquals(30, balance);
            assertEquals(1, withdrawals);
        });
    }

    @Test
    void travelBonusOnlyAppliesToHomeDelaysManagedByAtlasFactions() throws ReflectiveOperationException {
        dispatch(leader, "perks activate instant");
        Location home = leader.getLocation();
        faction.setHome(home);
        Location start = home.clone().add(3, 0, 0);
        leader.teleport(start);
        AtomicInteger delegated = new AtomicInteger();
        BukkitEssentials essentials = new BukkitEssentials() {
            @Override
            public boolean handleTeleport(Player player, Location location) {
                delegated.incrementAndGet();
                assertSame(leader, player);
                assertEquals(home, location);
                return true;
            }
        };
        withIntegration(EssentialsHook.class, essentials, () -> {
            dispatch(leader, "home");
            assertEquals(1, delegated.get());
            assertFalse(member(leader).isWarmingUp());
            assertEquals(start, leader.getLocation(), "Essentials owns the teleport even with a 100% travel perk");
        });
        dispatch(leader, "home");
        assertEquals(home, leader.getLocation(), () -> messages(leader));
        assertTrue(AtlasConfig.getInstance().getMenu().getStatsLabels().get("travel").contains("AtlasFactions"),
                "The perk label must identify whose warmups it reduces");
    }

    @Test
    void upgradeMenuShowsBonusInBothLimitsAndKeepsPurchasedLevelSeparate() {
        FactionUpgradeMenu menu = new FactionUpgradeMenu(leader);
        String lore = upgradeLore(menu);
        assertTrue(lore.contains("Current warp amount 12"), lore);
        assertTrue(lore.contains("Purchased 10") && lore.contains("Perk +2"), lore);
        assertTrue(lore.contains("Next warp amount 17"), lore);
        dispatch(leader, "perks reset");
        menu.init();
        assertTrue(upgradeLore(menu).contains("Current warp amount 10"));
        assertEquals(0, faction.getUpgrade(UpgradeType.WARPS).getLevel());
    }

    private String upgradeLore(FactionUpgradeMenu menu) {
        return ChatColor.stripColor(menu.getInventory().getItem(25).getItemMeta().getLore().toString());
    }
}
