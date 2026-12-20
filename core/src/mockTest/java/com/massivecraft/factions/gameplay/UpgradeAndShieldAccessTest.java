package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.event.FactionUpgradeEvent;
import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.integration.economy.EconomyIntegration;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpgradeAndShieldAccessTest extends GameplayTest {

    private Faction faction;
    private PlayerMock leader;
    private PlayerMock bob;
    private int withdrawals;
    private Runnable duringWithdrawal;

    @BeforeEach
    void setUp() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "upgrade-settings.vault", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.toggles.shields_lock", true);
        AtlasConfig.getInstance().reload();
        leader = player("Alice", Permission.CREATE, Permission.UPGRADES);
        faction = create(leader, "Ember");
        bob = player("Bob", Permission.UPGRADES, Permission.SHIELDS);
        member(bob).setFaction(faction, false);
        member(bob).setRole(Role.NORMAL);
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.UPGRADES, Access.ALLOW));
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.SHIELDS, Access.ALLOW));
    }

    @Test
    void onlyOneVaultWithdrawalForTwoMenusShowingTheSameTier() throws ReflectiveOperationException {
        dispatch(leader, "upgrades");
        dispatch(bob, "upgrades");
        withVault(() -> {
            assertTrue(Menu.getMenu(leader).execute(10, null));
            assertTrue(Menu.getMenu(bob).execute(10, null));
        });
        assertEquals(1, withdrawals);
        assertEquals(1, faction.getUpgrade(UpgradeType.CROPS).getLevel());
    }

    @Test
    void vaultCallbackCannotBuyTheSameUpgradeDuringWithdrawal() throws ReflectiveOperationException {
        dispatch(leader, "upgrades");
        dispatch(bob, "upgrades");
        duringWithdrawal = () -> assertTrue(Menu.getMenu(bob).execute(10, null));
        withVault(() -> assertTrue(Menu.getMenu(leader).execute(10, null)));
        assertEquals(1, withdrawals);
        assertEquals(1, faction.getUpgrade(UpgradeType.CROPS).getLevel());
    }

    @Test
    void tierChangedDuringUpgradeEventIsNotPurchasedAgain() throws ReflectiveOperationException {
        dispatch(bob, "upgrades");
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onUpgrade(FactionUpgradeEvent event) {
                faction.setUpgrade(UpgradeType.CROPS, 2);
            }
        }, plugin);
        withVault(() -> assertTrue(Menu.getMenu(bob).execute(10, null)));
        assertEquals(0, withdrawals);
        assertEquals(2, faction.getUpgrade(UpgradeType.CROPS).getLevel());
    }

    @Test
    void revokedUpgradeAccessStopsPaymentFromAnOpenMenu() throws ReflectiveOperationException {
        dispatch(bob, "upgrades");
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.UPGRADES, Access.DENY));
        withVault(() -> assertTrue(Menu.getMenu(bob).execute(10, null)));
        assertEquals(0, withdrawals);
        assertEquals(0, faction.getUpgrade(UpgradeType.CROPS).getLevel());
    }

    @Test
    void revokedShieldAccessStopsAnOpenConfirmation() {
        dispatch(bob, "shield");
        assertTrue(Menu.getMenu(bob).execute(0, null));
        Menu confirm = Menu.getMenu(bob);
        assertEquals(MenuType.CONFIRM_DENY, confirm.getType());
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.SHIELDS, Access.DENY));
        assertTrue(confirm.execute(0, null));
        assertEquals(-1, faction.getPendingShieldStart());
    }

    @Test
    void revocationDuringTheEventPreservesFactionPoints() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "upgrade-settings.vault", false);
        AtlasConfig.getInstance().reload();
        faction.addPoints(200);
        dispatch(bob, "upgrades");
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onUpgrade(FactionUpgradeEvent event) {
                faction.setPermission(Role.NORMAL, PermissableAction.UPGRADES, Access.DENY);
            }
        }, plugin);
        assertTrue(Menu.getMenu(bob).execute(10, null));
        assertEquals(200, faction.getPoints());
        assertEquals(0, faction.getUpgrade(UpgradeType.CROPS).getLevel());
    }

    @Test
    void revokedShieldAccessAlsoPreventsDisablingTheSchedule() {
        faction.setShieldStart(2);
        faction.setShieldEnd(7);
        dispatch(bob, "shield");
        int disable = AtlasConfig.getInstance().getMenu().getShieldDisableSlot();
        assertTrue(Menu.getMenu(bob).execute(disable, null));
        Menu confirm = Menu.getMenu(bob);
        assertEquals(MenuType.CONFIRM_DENY, confirm.getType());
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.SHIELDS, Access.DENY));
        assertTrue(confirm.execute(0, null));
        assertEquals(2, faction.getShieldStart());
        assertEquals(7, faction.getShieldEnd());
    }

    private void withVault(Runnable scenario) throws ReflectiveOperationException {
        EconomyIntegration vault = (EconomyIntegration) Proxy.newProxyInstance(
                EconomyIntegration.class.getClassLoader(), new Class<?>[]{EconomyIntegration.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getBalance": return 500.0;
                        case "withdraw":
                            assertEquals(100.0, args[1]);
                            withdrawals++;
                            if (withdrawals == 1 && duringWithdrawal != null) duringWithdrawal.run();
                            return true;
                        default: throw new AssertionError(method.getName());
                    }
                });
        Field instance = EconomyHook.class.getDeclaredField("instance");
        instance.setAccessible(true);
        Object previous = instance.get(null);
        try {
            instance.set(null, vault);
            scenario.run();
        } finally {
            instance.set(null, previous);
        }
    }
}
