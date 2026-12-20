package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.menus.TNTFillMenu;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberMenuAccessTest extends GameplayTest {

    private Faction faction;
    private PlayerMock viewer;
    private PlayerMock target;

    @BeforeEach
    void setUp() {
        faction = create(player("Alice", Permission.CREATE), "Ember");
        viewer = player("Bob", Permission.INVENTORY_SEE, Permission.TNTFILL, Permission.PERMISSIONS);
        member(viewer).setFaction(faction, false);
        member(viewer).setRole(Role.NORMAL);
        target = player("Cara");
        member(target).setFaction(faction, false);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void staffPreviewStopsWhenChestOrBypassIsDisabled(boolean disableChest) {
        member(viewer).setIsAdminBypassing(true);
        faction.getChestInventory().setItem(0, new ItemStack(Material.APPLE));
        dispatch(viewer, "chest Ember");
        Menu preview = Menu.getMenu(viewer);
        assertEquals(Material.APPLE, preview.getInventory().getItem(0).getType());
        if (disableChest) {
            ConfigurationTestFiles.set(plugin, "factions.yml", "commands.chest", false);
            AtlasConfig.getInstance().reload();
        } else {
            member(viewer).setIsAdminBypassing(false);
        }
        faction.getChestInventory().setItem(0, new ItemStack(Material.DIAMOND));
        preview.menuUpdate().run();
        assertNull(preview.getInventory().getItem(0));
        assertNull(Menu.getMenu(viewer));
        assertEquals(Material.DIAMOND, faction.getChestInventory().getItem(0).getType());
    }

    @Test
    void externalStaffPreviewClosesWhenChestGrowsAndReopensAtTheNewSize() {
        Faction other = create(player("Dana", Permission.CREATE), "River");
        member(viewer).setIsAdminBypassing(true);
        other.getChestInventory().setItem(0, new ItemStack(Material.APPLE));
        dispatch(viewer, "chest River");
        Menu preview = Menu.getMenu(viewer);
        assertEquals(9, preview.getInventory().getSize());
        other.setUpgrade(UpgradeType.CHEST_STORAGE, 1);
        other.getChestInventory().setItem(17, new ItemStack(Material.DIAMOND));

        preview.menuUpdate().run();
        assertNull(Menu.getMenu(viewer));
        assertNull(preview.getInventory().getItem(0));
        dispatch(viewer, "chest River");
        Menu refreshed = Menu.getMenu(viewer);
        assertEquals(18, refreshed.getInventory().getSize());
        assertEquals(Material.APPLE, refreshed.getInventory().getItem(0).getType());
        assertEquals(Material.DIAMOND, refreshed.getInventory().getItem(17).getType());
    }

    @ParameterizedTest
    @ValueSource(strings = {"selector", "money", "exp", "tnt"})
    void vaultViewsCloseWhenTheFactionRevokesViewingAccess(String view) {
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.VAULT, Access.ALLOW));
        dispatch(viewer, "vault");
        Menu selector = Menu.getMenu(viewer);
        int slot = AtlasConfig.getInstance().getMenu().getMoneyVaultSlot();
        if (!"selector".equals(view)) {
            if ("exp".equals(view)) slot = AtlasConfig.getInstance().getMenu().getExpVaultSlot();
            if ("tnt".equals(view)) slot = AtlasConfig.getInstance().getMenu().getTntVaultSlot();
            assertTrue(selector.execute(slot, null));
            slot = AtlasConfig.getInstance().getMenu().getVaultInformationSlot();
        }
        Menu open = Menu.getMenu(viewer);
        assertNotNull(open.getInventory().getItem(slot));
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.VAULT, Access.DENY));
        open.menuUpdate().run();
        assertNull(Menu.getMenu(viewer));
        assertNull(open.getInventory().getItem(slot));
        assertFalse(open.execute(slot, null));
    }

    @Test
    void disablingVaultBeforeTheNextRefreshStopsASelectorClick() {
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.VAULT, Access.ALLOW));
        dispatch(viewer, "vault");
        Menu selector = Menu.getMenu(viewer);
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.vault", false);
        AtlasConfig.getInstance().reload();
        selector.execute(AtlasConfig.getInstance().getMenu().getMoneyVaultSlot(), null);
        assertNull(Menu.getMenu(viewer));
    }

    @Test
    void revokedViewCannotTransferBeforeRefreshEvenWithWithdrawalAccess() {
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.VAULT, Access.ALLOW));
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.TNT_WITHDRAW, Access.ALLOW));
        faction.depositTNT(64);
        dispatch(viewer, "vault");
        Menu.getMenu(viewer).execute(AtlasConfig.getInstance().getMenu().getTntVaultSlot(), null);
        Menu detail = Menu.getMenu(viewer);
        detail.execute(AtlasConfig.getInstance().getMenu().getVaultAddSlot(), null);
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.VAULT, Access.DENY));
        detail.execute(AtlasConfig.getInstance().getMenu().getVaultWithdrawSlot(), null);
        assertEquals(64, faction.getTNT());
        assertFalse(viewer.getInventory().contains(Material.TNT));
        assertNull(Menu.getMenu(viewer));
    }

    @Test
    void disablingTntClosesTheDetailViewWithoutDisablingOtherVaults() {
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.VAULT, Access.ALLOW));
        dispatch(viewer, "vault");
        int slot = AtlasConfig.getInstance().getMenu().getTntVaultSlot();
        assertTrue(Menu.getMenu(viewer).execute(slot, null));
        Menu detail = Menu.getMenu(viewer);
        int info = AtlasConfig.getInstance().getMenu().getVaultInformationSlot();
        assertNotNull(detail.getInventory().getItem(info));
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.tnt-vault", false);
        AtlasConfig.getInstance().reload();
        faction.depositTNT(25);
        detail.menuUpdate().run();
        assertNull(detail.getInventory().getItem(info));
        assertFalse(detail.execute(info, null));
        assertNull(Menu.getMenu(viewer));
        assertEquals(25, faction.getTNT());
        dispatch(viewer, "vault");
        assertFalse(Menu.getMenu(viewer).execute(slot, null));
        assertTrue(Menu.getMenu(viewer).execute(AtlasConfig.getInstance().getMenu().getExpVaultSlot(), null));
        assertNotNull(Menu.getMenu(viewer).getInventory().getItem(info));
    }

    @ParameterizedTest
    @ValueSource(strings = {"membership", "permission", "logout"})
    void baseScanRequiresCurrentAccessAtCompletion(String loss) {
        FLocation center = new FLocation(viewer);
        Board.getInstance().setFactionAt(faction, center);
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.BASEREGION, Access.ALLOW));
        dispatch(viewer, "setbaseregion 1");
        ticks(5);
        assertTrue(faction.isInsideBaseRegion(center));
        FLocation next = center.getRelative(1, 0);
        Board.getInstance().setFactionAt(faction, next);
        viewer.teleport(viewer.getLocation().add(16, 0, 0));
        dispatch(viewer, "setbaseregion 1");
        if ("membership".equals(loss)) member(viewer).resetFactionData();
        if ("permission".equals(loss)) {
            assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.BASEREGION, Access.DENY));
        }
        if ("logout".equals(loss)) assertTrue(viewer.disconnect());
        ticks(5);
        assertTrue(faction.isInsideBaseRegion(center));
        assertFalse(faction.isInsideBaseRegion(next));
    }

    private Menu inspect() {
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.INVENTORY_SEE, Access.ALLOW));
        target.getInventory().setItem(0, new ItemStack(Material.APPLE));
        dispatch(viewer, "invsee Cara");
        Menu menu = Menu.getMenu(viewer);
        assertEquals(Material.APPLE, menu.getInventory().getItem(0).getType());
        return menu;
    }

    private void assertInspectionEnded(Menu menu) {
        target.getInventory().setItem(0, new ItemStack(Material.DIAMOND));
        menu.menuUpdate().run();
        assertNull(menu.getInventory().getItem(0));
        assertNull(Menu.getMenu(viewer));
    }

    @Test
    void inspectionStopsWhenTheTargetLeaves() {
        Menu menu = inspect();
        member(target).resetFactionData();
        assertInspectionEnded(menu);
    }

    @Test
    void inspectionStopsWhenAccessIsRevoked() {
        Menu menu = inspect();
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.INVENTORY_SEE, Access.DENY));
        assertInspectionEnded(menu);
    }

    @Test
    void inspectionStopsWhenTheTargetDisconnects() {
        Menu menu = inspect();
        assertTrue(target.disconnect());
        menu.menuUpdate().run();
        assertNull(menu.getInventory().getItem(0));
        assertNull(Menu.getMenu(viewer));
    }

    @ParameterizedTest
    @EnumSource(value = ClickType.class, names = {"LEFT", "RIGHT"})
    void revokedFillPermissionStopsBothDispenserTransfers(ClickType click) {
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.TNT_FILL, Access.ALLOW));
        AtomicInteger transfers = new AtomicInteger();
        TNTFillMenu menu = new TNTFillMenu(viewer) {
            @Override
            public int fillTNT(FPlayer player, Location location, int radius, int amount, boolean fill) {
                assertEquals(click == ClickType.LEFT, fill);
                transfers.incrementAndGet();
                return 1;
            }
        };
        menu.displayMenu();
        int slot = AtlasConfig.getInstance().getMenu().getTntFillSlot();
        InventoryClickEvent event = new InventoryClickEvent(viewer.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                slot, click, InventoryAction.PICKUP_ALL);
        assertTrue(menu.execute(slot, event));
        assertEquals(1, transfers.get());
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.TNT_FILL, Access.DENY));
        assertTrue(menu.execute(slot, event));
        assertEquals(1, transfers.get());
    }

    private void openMission(String style) {
        // Keep random selection, but avoid MockBukkit's unsupported legacy material conversion.
        ConfigurationTestFiles.set(plugin, "menus.yml", "mission-settings.missions.2.settings.target", "STONE");
        ConfigurationTestFiles.set(plugin, "menus.yml", "mission-settings.missions.4.settings.target", "ZOMBIE");
        ConfigurationTestFiles.set(plugin, "menus.yml", "mission-settings.style", style);
        AtlasConfig.getInstance().reload();
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.MISSION_CONTROL, Access.ALLOW));
        dispatch(viewer, "mission");
    }

    @Test
    void aManualSelectionRequiresCurrentMissionControl() {
        openMission("SELECT");
        Menu menu = Menu.getMenu(viewer);
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.MISSION_CONTROL, Access.DENY));
        assertTrue(menu.execute(2, null));
        assertNull(faction.getMissionStatus());
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.MISSION_CONTROL, Access.ALLOW));
        assertTrue(menu.execute(2, null));
        assertNotNull(faction.getMissionStatus());
    }

    @Test
    void missionSpinRechecksAccessBeforeAssigningTheObjective() {
        openMission("RANDOM");
        assertTrue(Menu.getMenu(viewer).execute(AtlasConfig.getInstance().getMenu().getMissionRandomSlot(), null));
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.MISSION_CONTROL, Access.DENY));
        ticks(150);
        assertNull(faction.getMissionType());
        assertNull(faction.getMissionStatus());
    }

    @Test
    void losingMissionControlCannotEraseAnActiveObjective() {
        openMission("RANDOM");
        assertTrue(Menu.getMenu(viewer).execute(AtlasConfig.getInstance().getMenu().getMissionRandomSlot(), null));
        ticks(150);
        assertNotNull(faction.getMissionStatus());
        dispatch(viewer, "mission");
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.MISSION_CONTROL, Access.DENY));
        assertTrue(Menu.getMenu(viewer).execute(AtlasConfig.getInstance().getMenu().getMissionDisableSlot(), null));
        assertNotNull(faction.getMissionStatus());
    }
}
