package com.massivecraft.factions.gameplay;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.modules.permissions.Access;
import com.massivecraft.factions.modules.permissions.PermissableAction;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionActionRecord;
import com.massivecraft.factions.modules.records.FactionChestAction;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.structure.Role;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.inventory.ItemStackMock;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactionChestTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE, Permission.CHEST, Permission.TAG);
        faction = create(leader, "River");
    }

    @Test
    void disablingTheChestBlocksOpenViewsAndKeepsItemsForReactivation() {
        dispatch(leader, "chest");
        Inventory chest = leader.getOpenInventory().getTopInventory();
        chest.setItem(0, new ItemStack(Material.DIAMOND, 3));
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.chest", false);
        AtlasConfig.getInstance().reload();
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        leader.closeInventory();
        dispatch(leader, "chest");
        assertNotSame(chest, leader.getOpenInventory().getTopInventory());
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.chest", true);
        AtlasConfig.getInstance().reload();
        dispatch(leader, "chest");
        assertEquals(new ItemStack(Material.DIAMOND, 3), leader.getOpenInventory().getTopInventory().getItem(0));
    }

    @Test
    void renameKeepsTheContentsAndLogsWithdrawalsUnderTheNewTag() {
        dispatch(leader, "chest");
        Inventory chest = leader.getOpenInventory().getTopInventory();
        assertTrue(leader.getOpenInventory().getTitle().contains("River"));
        chest.setItem(0, new ItemStack(Material.DIAMOND, 3));
        leader.closeInventory();
        dispatch(leader, "tag Grove");
        assertEquals("Grove", faction.getTag());
        dispatch(leader, "chest");
        assertEquals(3, leader.getOpenInventory().getTopInventory().getItem(0).getAmount());
        click(0, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        assertFalse(onlyAction().isStatus());
        assertTrue(leader.getOpenInventory().getTitle().contains("Grove"));
    }

    @Test
    void openChestRemainsSharedDuringRenameAndRefreshesAfterTheLastViewerLeaves() {
        dispatch(leader, "chest");
        Inventory chest = leader.getOpenInventory().getTopInventory();
        dispatch(leader, "tag Grove");
        assertEquals("Grove", faction.getTag());
        assertSame(chest, faction.getChestInventory());
        chest.setItem(0, new ItemStack(Material.EMERALD));
        click(0, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
        assertFalse(onlyAction().isStatus());
        leader.closeInventory();
        dispatch(leader, "chest");
        assertTrue(leader.getOpenInventory().getTitle().contains("Grove"));
        assertEquals(Material.EMERALD, faction.getChestInventory().getItem(0).getType());
    }

    @Test
    void shiftClickFromPlayerInventoryRecordsADeposit() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        leader.getOpenInventory().setItem(chest.getSize(), new ItemStack(Material.IRON_INGOT, 5));
        click(chest.getSize(), ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
        FactionChestAction deposit = onlyAction();
        assertTrue(deposit.isStatus());
        assertEquals(5, deposit.getAmount());
    }

    @Test
    void rightClickWithdrawsTheLargerHalfOfAnOddStack() {
        dispatch(leader, "chest");
        faction.getChestInventory().setItem(0, new ItemStack(Material.DIAMOND, 9));
        click(0, ClickType.RIGHT, InventoryAction.PICKUP_HALF);
        FactionChestAction withdrawal = onlyAction();
        assertFalse(withdrawal.isStatus());
        assertEquals(5, withdrawal.getAmount());
    }

    @Test
    void addingOneItemToAnExistingStackRecordsOneDeposit() {
        dispatch(leader, "chest");
        faction.getChestInventory().setItem(0, new ItemStack(Material.DIAMOND, 12));
        leader.setItemOnCursor(new ItemStack(Material.DIAMOND, 7));
        click(0, ClickType.RIGHT, InventoryAction.PLACE_ONE);
        FactionChestAction deposit = onlyAction();
        assertTrue(deposit.isStatus());
        assertEquals(1, deposit.getAmount());
    }

    @Test
    void shiftClickOnlyRecordsTheSpaceLeftInTheChest() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        for (int slot = 0; slot < chest.getSize(); slot++) chest.setItem(slot, new ItemStack(Material.STONE, 64));
        chest.setItem(0, new ItemStack(Material.IRON_INGOT, 62));
        leader.getOpenInventory().setItem(chest.getSize(), new ItemStack(Material.IRON_INGOT, 10));
        click(chest.getSize(), ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
        assertEquals(2, onlyAction().getAmount());
    }

    @Test
    void shiftWithdrawalCannotUseArmorOrOffhandSlotsAsStorage() {
        dispatch(leader, "chest");
        faction.getChestInventory().setItem(0, new ItemStack(Material.IRON_INGOT, 16));
        for (int slot = 0; slot < 36; slot++) leader.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        click(0, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
        leader.getInventory().setItem(8, new ItemStack(Material.IRON_INGOT, 61));
        click(0, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
        assertEquals(3, onlyAction().getAmount());
        assertFalse(onlyAction().isStatus());
    }

    @Test
    void partialPlacementRespectsTheItemLimitAndLeavesTheClickUnmodified() {
        dispatch(leader, "chest");
        faction.getChestInventory().setItem(0, new ItemStack(Material.ENDER_PEARL, 14));
        leader.setItemOnCursor(new ItemStack(Material.ENDER_PEARL, 8));
        InventoryClickEvent event = click(0, ClickType.LEFT, InventoryAction.PLACE_SOME);
        assertTrue(onlyAction().isStatus());
        assertEquals(2, onlyAction().getAmount());
        assertEquals(8, event.getCursor().getAmount());
        assertEquals(14, event.getCurrentItem().getAmount());
    }

    @Test
    void doubleClickCanCollectMoreItemsThanTheCursorStartedWith() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, new ItemStack(Material.DIAMOND, 15));
        leader.setItemOnCursor(new ItemStack(Material.DIAMOND));
        click(chest.getSize(), ClickType.DOUBLE_CLICK, InventoryAction.COLLECT_TO_CURSOR);
        assertEquals(15, onlyAction().getAmount());
        assertFalse(onlyAction().isStatus());
    }

    @Test
    void collectToCursorOnlyCountsTheContributionFromChestSlots() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, new ItemStack(Material.DIAMOND, 64));
        chest.setItem(1, new ItemStack(Material.DIAMOND, 3));
        leader.getInventory().setItem(3, new ItemStack(Material.DIAMOND, 5));
        leader.setItemOnCursor(new ItemStack(Material.DIAMOND, 54));
        click(chest.getSize(), ClickType.DOUBLE_CLICK, InventoryAction.COLLECT_TO_CURSOR);
        assertFalse(onlyAction().isStatus());
        assertEquals(5, onlyAction().getAmount());
    }

    @Test
    void swapRecordsBothTheWithdrawalAndTheDeposit() {
        dispatch(leader, "chest");
        faction.getChestInventory().setItem(0, new ItemStack(Material.EMERALD, 9));
        leader.setItemOnCursor(new ItemStack(Material.DIAMOND, 7));
        click(0, ClickType.LEFT, InventoryAction.SWAP_WITH_CURSOR);
        assertSwap();
    }

    @Test
    void numberKeySwapRecordsTheSelectedHotbarStack() {
        dispatch(leader, "chest");
        faction.getChestInventory().setItem(0, new ItemStack(Material.EMERALD, 9));
        leader.getInventory().setItem(3, new ItemStack(Material.DIAMOND, 7));
        server.getPluginManager().callEvent(new InventoryClickEvent(leader.getOpenInventory(),
                InventoryType.SlotType.CONTAINER, 0, ClickType.NUMBER_KEY, InventoryAction.HOTBAR_SWAP, 3));
        assertSwap();
    }

    private void assertSwap() {
        List<FactionActionRecord> records = Records.getInstance().getRecords(faction, FactionAction.CHEST);
        assertEquals(2, records.size());
        FactionChestAction withdrawal = (FactionChestAction) records.get(0);
        FactionChestAction deposit = (FactionChestAction) records.get(1);
        assertFalse(withdrawal.isStatus());
        assertEquals("EMERALD", withdrawal.getMaterial());
        assertEquals(9, withdrawal.getAmount());
        assertTrue(deposit.isStatus());
        assertEquals("DIAMOND", deposit.getMaterial());
        assertEquals(7, deposit.getAmount());
    }

    @Test
    void cancellationByALaterListenerDoesNotLeaveAPhantomRecord() {
        dispatch(leader, "chest");
        faction.getChestInventory().setItem(0, new ItemStack(Material.EMERALD, 3));
        server.getPluginManager().registerEvent(InventoryClickEvent.class, new Listener() {}, EventPriority.HIGH,
                (listener, event) -> ((InventoryClickEvent) event).setCancelled(true), plugin);
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
    }

    @Test
    void clickingWithoutMovingAnythingCreatesNoRecord() {
        dispatch(leader, "chest");
        faction.getChestInventory().setItem(0, new ItemStack(Material.DIAMOND, 64));
        click(0, ClickType.LEFT, InventoryAction.NOTHING);
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
    }

    @Test
    void anotherInventoryWithTheSameTitleIsNotAFactionChest() {
        dispatch(leader, "chest");
        String title = leader.getOpenInventory().getTitle();
        leader.closeInventory();
        Inventory unrelated = server.createInventory(null, 27, title);
        unrelated.setItem(0, new ItemStack(Material.DIAMOND));
        leader.openInventory(unrelated);
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        ItemStack stone = new ItemStack(Material.STONE);
        assertFalse(drag(leader, stone, Collections.singletonMap(1, stone)).isCancelled());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
    }

    @Test
    void staleViewerCannotMoveItemsAfterChangingFactions() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, new ItemStack(Material.DIAMOND));
        Faction other = Factions.getInstance().createFaction();
        member(leader).setFaction(other, false);
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
        assertTrue(Records.getInstance().getRecords(other, FactionAction.CHEST).isEmpty());
        ticks(2);
        assertFalse(chest.getViewers().contains(leader));
    }

    @Test
    void revokedAccessStopsWithdrawalsFromAnOpenChest() {
        PlayerMock viewer = openAsMember();
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, new ItemStack(Material.DIAMOND, 4));
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.CHEST, Access.DENY));
        assertTrue(click(viewer, 0, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
        ticks(2);
        assertFalse(chest.getViewers().contains(viewer));
    }

    @Test
    void demotionRechecksTheCurrentRoleAndPreservesAdminBypass() {
        PlayerMock viewer = openAsMember();
        assertTrue(faction.setPermission(Role.RECRUIT, PermissableAction.CHEST, Access.DENY));
        member(viewer).setRole(Role.RECRUIT);
        faction.getChestInventory().setItem(0, new ItemStack(Material.EMERALD));
        member(viewer).setIsAdminBypassing(true);
        assertFalse(click(viewer, 0, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        member(viewer).setIsAdminBypassing(false);
        assertTrue(click(viewer, 0, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        assertFalse(onlyAction().isStatus());
        Inventory other = server.createInventory(null, 27);
        viewer.openInventory(other);
        ticks(2);
        assertSame(other, viewer.getOpenInventory().getTopInventory());
    }

    @Test
    void dragRecordsOnlyItemsAddedToTheTopInventory() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, new ItemStack(Material.EMERALD, 5));
        Map<Integer, ItemStack> slots = new HashMap<>();
        slots.put(0, new ItemStack(Material.EMERALD, 7));
        slots.put(1, new ItemStack(Material.EMERALD, 2));
        slots.put(chest.getSize(), new ItemStack(Material.EMERALD, 2));
        assertFalse(drag(leader, new ItemStack(Material.EMERALD, 6), slots).isCancelled());
        FactionChestAction deposit = onlyAction();
        assertTrue(deposit.isStatus());
        assertEquals("EMERALD", deposit.getMaterial());
        assertEquals(4, deposit.getAmount());
    }

    @Test
    void creativeDragCountsFilledSlotsEvenWhenTheCursorHasOnlyOneItem() {
        leader.setGameMode(GameMode.CREATIVE);
        dispatch(leader, "chest");
        ItemStack cursor = new ItemStack(Material.EMERALD);
        ItemStack filled = new ItemStack(Material.EMERALD, 64);
        assertFalse(drag(leader, cursor, Collections.singletonMap(0, filled)).isCancelled());
        assertEquals(64, onlyAction().getAmount());
        assertEquals(1, cursor.getAmount());
    }

    @Test
    void revokedAccessStopsADragBeforeItTouchesTheChest() {
        PlayerMock viewer = openAsMember();
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.CHEST, Access.DENY));
        ItemStack item = new ItemStack(Material.DIAMOND);
        assertTrue(drag(viewer, item, Collections.singletonMap(0, item)).isCancelled());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
    }

    @Test
    void cancelledDragsAndPlayerOnlySlotsLeaveNoRecord() {
        dispatch(leader, "chest");
        int playerSlot = faction.getChestInventory().getSize();
        ItemStack stone = new ItemStack(Material.STONE);
        assertFalse(drag(leader, stone, Collections.singletonMap(playerSlot, stone)).isCancelled());
        server.getPluginManager().registerEvent(InventoryDragEvent.class, new Listener() {}, EventPriority.HIGHEST,
                (listener, event) -> ((InventoryDragEvent) event).setCancelled(true), plugin);
        ItemStack emerald = new ItemStack(Material.EMERALD);
        assertTrue(drag(leader, emerald, Collections.singletonMap(0, emerald)).isCancelled());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
    }

    @Test
    void dragCannotDepositIntoAnotherFactionsChestAfterSwitchingFactions() {
        PlayerMock viewer = openAsMember();
        Faction other = Factions.getInstance().createFaction();
        member(viewer).setFaction(other, false);
        ItemStack emerald = new ItemStack(Material.EMERALD);
        assertTrue(drag(viewer, emerald, Collections.singletonMap(0, emerald)).isCancelled());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
        assertTrue(Records.getInstance().getRecords(other, FactionAction.CHEST).isEmpty());
    }

    @Test
    void adminChestPreviewCannotAcceptClicksOrDragDeposits() {
        member(leader).setIsAdminBypassing(true);
        dispatch(leader, "chest River");
        Inventory preview = leader.getOpenInventory().getTopInventory();
        assertNotSame(faction.getChestInventory(), preview);
        assertEquals(faction.getChestInventory().getSize(), preview.getSize());
        ItemStack item = new ItemStack(Material.DIAMOND);
        leader.setItemOnCursor(item);
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        assertTrue(drag(leader, item, Collections.singletonMap(0, item)).isCancelled());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
    }

    @Test
    void configuredBlacklistRejectsDepositsButAllowsExistingItemsOut() {
        dispatch(leader, "chest");
        leader.setItemOnCursor(new ItemStack(Material.STONE, 8));
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
        leader.setItemOnCursor(null);
        faction.getChestInventory().setItem(0, new ItemStack(Material.STONE, 8));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        assertFalse(onlyAction().isStatus());
        assertEquals(8, onlyAction().getAmount());
    }

    @Test
    void blacklistCoversSwapsShiftClicksAndMixedDragsWithoutPartialRecords() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, new ItemStack(Material.EMERALD));
        ItemStack banned = new ItemStack(Material.STONE, 4);
        leader.setItemOnCursor(banned);
        assertTrue(click(0, ClickType.LEFT, InventoryAction.SWAP_WITH_CURSOR).isCancelled());
        assertTrue(click(1, ClickType.RIGHT, InventoryAction.PLACE_ONE).isCancelled());
        leader.setItemOnCursor(null);
        leader.getOpenInventory().setItem(chest.getSize(), banned);
        assertTrue(click(chest.getSize(), ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY).isCancelled());
        assertFalse(click(chest.getSize(), ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
        leader.getInventory().setItem(3, banned);
        InventoryClickEvent hotbar = new InventoryClickEvent(leader.getOpenInventory(),
                InventoryType.SlotType.CONTAINER, 0, ClickType.NUMBER_KEY, InventoryAction.HOTBAR_SWAP, 3);
        server.getPluginManager().callEvent(hotbar);
        assertTrue(hotbar.isCancelled());
        leader.getInventory().setItemInOffHand(banned);
        assertTrue(click(0, ClickType.SWAP_OFFHAND, InventoryAction.HOTBAR_SWAP).isCancelled());
        Map<Integer, ItemStack> slots = new HashMap<>();
        slots.put(1, new ItemStack(Material.STONE, 2));
        slots.put(chest.getSize() + 1, new ItemStack(Material.STONE, 2));
        assertTrue(drag(leader, banned, slots).isCancelled());
        assertEquals(Material.EMERALD, chest.getItem(0).getType());
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
    }

    @Test
    void blacklistReloadMatchesLegacyDataAndIgnoresDisplayMetadata() {
        dispatch(leader, "chest");
        setBlacklist("WOOL:14", "diamond", "INVALID_MATERIAL", "STONE:999");
        ItemStack diamond = new ItemStack(Material.DIAMOND);
        ItemMeta meta = diamond.getItemMeta();
        meta.setDisplayName("Custom");
        diamond.setItemMeta(meta);
        leader.setItemOnCursor(diamond);
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        leader.setItemOnCursor(new ItemStack(Material.RED_WOOL));
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        leader.setItemOnCursor(new ItemStack(Material.BLUE_WOOL));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        leader.setItemOnCursor(new ItemStack(Material.STONE));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        setBlacklist();
        leader.setItemOnCursor(diamond);
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        assertEquals(3, Records.getInstance().getRecords(faction, FactionAction.CHEST).size());
    }

    @Test
    @SuppressWarnings("removal")
    void blacklistAcceptsNativeMaterialsMissingFromXSeries() {
        // The mock API predates Paper 26. Use a Bukkit name absent from XSeries just like a new block.
        Material nativeType = Material.LEGACY_STONE;
        assertSame(nativeType, Material.getMaterial(nativeType.name()));
        assertFalse(XMaterial.matchXMaterial(nativeType.name()).isPresent());
        setBlacklist(nativeType.name());
        ItemStack item = new ItemStack(Material.STONE) {
            @Override
            public Material getType() {
                return nativeType;
            }
        };
        assertTrue(AtlasConfig.getInstance().getFaction().isChestItemBlacklisted(item));
        assertFalse(AtlasConfig.getInstance().getFaction().isChestItemBlacklisted(new ItemStack(Material.STONE)));
    }

    @Test
    void legacyDataSelectsTheVariantEvenWhenTheBaseNameIsModern() {
        dispatch(leader, "chest");
        setBlacklist("STONE:1", "STONE:999");
        leader.setItemOnCursor(new ItemStack(Material.GRANITE));
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        leader.setItemOnCursor(new ItemStack(Material.STONE));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        leader.setItemOnCursor(new ItemStack(Material.DIORITE));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
    }

    @Test
    void malformedBlacklistReloadKeepsPreviousRestrictionsOnAnOpenChest() {
        dispatch(leader, "chest");
        setBlacklist("DIAMOND");
        ConfigurationTestFiles.set(plugin, "factions.yml", "chest-settings.blacklisted-items", "EMERALD");
        AtlasConfig.getInstance().reload();
        leader.setItemOnCursor(new ItemStack(Material.DIAMOND));
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        leader.setItemOnCursor(new ItemStack(Material.EMERALD));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
    }

    @Test
    void bundleActionsCannotMoveRestrictedItemsIntoTheChest() {
        dispatch(leader, "chest");
        leader.setItemOnCursor(bundle(new ItemStack(Material.STONE)));
        assertTrue(click(0, ClickType.RIGHT, InventoryAction.PLACE_FROM_BUNDLE).isCancelled());
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, bundle());
        leader.setItemOnCursor(new ItemStack(Material.STONE));
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL_INTO_BUNDLE).isCancelled());
        chest.setItem(0, bundle(new ItemStack(Material.EMERALD, 63)));
        leader.setItemOnCursor(new ItemStack(Material.STONE, 2));
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PLACE_SOME_INTO_BUNDLE).isCancelled());
        ticks(2);
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
    }

    @Test
    void unpackingACursorBundleRecordsTheSelectedItemEvenOnImmediateClose() {
        setBlacklist();
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        ItemStack chosen = new ItemStack(Material.DIAMOND, 5);
        leader.setItemOnCursor(bundle(new ItemStack(Material.EMERALD, 3), chosen));
        assertFalse(click(1, ClickType.RIGHT, InventoryAction.PLACE_FROM_BUNDLE).isCancelled());
        chest.setItem(1, chosen);
        leader.closeInventory();
        assertTrue(onlyAction().isStatus());
        assertEquals("DIAMOND", onlyAction().getMaterial());
        chest.setItem(1, new ItemStack(Material.GOLD_INGOT, 25));
        ticks(2);
        assertEquals(5, onlyAction().getAmount());
    }

    @Test
    void movingPartOfAChestStackIntoACursorBundleRecordsOnlyTheWithdrawal() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, new ItemStack(Material.DIAMOND, 10));
        leader.setItemOnCursor(bundle(new ItemStack(Material.EMERALD, 60)));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PICKUP_SOME_INTO_BUNDLE).isCancelled());
        // MockBukkit dispatches the pre-click event. Apply the resulting slot as the server would.
        chest.setItem(0, new ItemStack(Material.DIAMOND, 6));
        ticks(2);
        assertFalse(onlyAction().isStatus());
        assertEquals("DIAMOND", onlyAction().getMaterial());
        assertEquals(4, onlyAction().getAmount());
    }

    @Test
    void placingPartOfAStackIntoAChestBundleRecordsTheActualDeposit() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, bundle(new ItemStack(Material.ENDER_PEARL, 15)));
        leader.setItemOnCursor(new ItemStack(Material.DIAMOND, 10));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PLACE_SOME_INTO_BUNDLE).isCancelled());
        chest.setItem(0, bundle(new ItemStack(Material.DIAMOND, 4), new ItemStack(Material.ENDER_PEARL, 15)));
        ticks(2);
        assertTrue(onlyAction().isStatus());
        assertEquals("DIAMOND", onlyAction().getMaterial());
        assertEquals(4, onlyAction().getAmount());
    }

    @Test
    void unpackingAChestBundlePreservesTheSelectedStacksMetadata() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        ItemStack plain = new ItemStack(Material.DIAMOND, 4);
        ItemStack named = new ItemStack(Material.DIAMOND, 7);
        ItemMeta meta = named.getItemMeta();
        meta.setDisplayName("Vault reward");
        named.setItemMeta(meta);
        chest.setItem(0, bundle(plain, named));
        assertFalse(click(0, ClickType.RIGHT, InventoryAction.PICKUP_FROM_BUNDLE).isCancelled());
        chest.setItem(0, bundle(plain));
        ticks(2);
        assertFalse(onlyAction().isStatus());
        assertEquals("DIAMOND", onlyAction().getMaterial());
        assertEquals(7, onlyAction().getAmount());
        assertEquals("&fVault reward", onlyAction().getTitle());
    }

    @Test
    void sameTickBundleTransfersByDifferentViewersAreRecordedOnceEach() {
        dispatch(leader, "chest");
        PlayerMock viewer = openAsMember();
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, bundle(new ItemStack(Material.GOLD_INGOT, 3)));
        leader.setItemOnCursor(new ItemStack(Material.GOLD_INGOT, 6));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL_INTO_BUNDLE).isCancelled());
        chest.setItem(0, bundle(new ItemStack(Material.GOLD_INGOT, 9)));
        assertFalse(click(viewer, 0, ClickType.RIGHT, InventoryAction.PICKUP_FROM_BUNDLE).isCancelled());
        chest.setItem(0, bundle());
        ticks(2);

        List<FactionActionRecord> records = Records.getInstance().getRecords(faction, FactionAction.CHEST);
        assertEquals(2, records.size());
        FactionChestAction deposit = (FactionChestAction) records.get(0);
        FactionChestAction withdrawal = (FactionChestAction) records.get(1);
        assertEquals(leader.getUniqueId().toString(), deposit.getUUID());
        assertTrue(deposit.isStatus());
        assertEquals(6, deposit.getAmount());
        assertEquals(viewer.getUniqueId().toString(), withdrawal.getUUID());
        assertFalse(withdrawal.isStatus());
        assertEquals(9, withdrawal.getAmount());
    }

    @Test
    void fullBundlePickupPrecedingADragKeepsBothRecordsInOrder() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, new ItemStack(Material.DIAMOND, 6));
        leader.setItemOnCursor(bundle());
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PICKUP_ALL_INTO_BUNDLE).isCancelled());
        chest.setItem(0, null);
        ItemStack emerald = new ItemStack(Material.EMERALD, 3);
        assertFalse(drag(leader, emerald, Collections.singletonMap(0, emerald)).isCancelled());
        chest.setItem(0, emerald);
        ticks(2);
        List<FactionActionRecord> records = Records.getInstance().getRecords(faction, FactionAction.CHEST);
        assertEquals(2, records.size());
        FactionChestAction withdrawal = (FactionChestAction) records.get(0);
        assertFalse(withdrawal.isStatus());
        assertEquals("DIAMOND", withdrawal.getMaterial());
        assertEquals(6, withdrawal.getAmount());
        assertTrue(((FactionChestAction) records.get(1)).isStatus());
    }

    @Test
    void cancelledUnchangedAndPlayerOnlyBundleClicksLeaveNoRecord() {
        dispatch(leader, "chest");
        Inventory chest = faction.getChestInventory();
        chest.setItem(0, bundle());
        leader.setItemOnCursor(new ItemStack(Material.DIAMOND));
        assertFalse(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL_INTO_BUNDLE).isCancelled());
        ticks(2);
        leader.getOpenInventory().setItem(chest.getSize(), bundle());
        assertFalse(click(chest.getSize(), ClickType.LEFT, InventoryAction.PLACE_ALL_INTO_BUNDLE).isCancelled());
        leader.getOpenInventory().setItem(chest.getSize(), bundle(new ItemStack(Material.DIAMOND)));
        server.getPluginManager().registerEvent(InventoryClickEvent.class, new Listener() {}, EventPriority.HIGHEST,
                (listener, event) -> ((InventoryClickEvent) event).setCancelled(true), plugin);
        assertTrue(click(0, ClickType.LEFT, InventoryAction.PLACE_ALL_INTO_BUNDLE).isCancelled());
        chest.setItem(0, bundle(new ItemStack(Material.DIAMOND)));
        ticks(2);
        assertTrue(Records.getInstance().getRecords(faction, FactionAction.CHEST).isEmpty());
    }

    private ItemStack bundle(ItemStack... contents) {
        ItemStack bundle = new ItemStack(Material.BUNDLE);
        BundleMeta meta = (BundleMeta) bundle.getItemMeta();
        meta.setItems(Arrays.asList(contents));
        bundle.setItemMeta(meta);
        return bundle;
    }

    private void setBlacklist(String... materials) {
        ConfigurationTestFiles.set(plugin, "factions.yml", "chest-settings.blacklisted-items", Arrays.asList(materials));
        AtlasConfig.getInstance().reload();
    }

    @Test
    void persistedChestReopensWithItsFactionTitleAndContents() {
        // MockBukkit stores its own stack implementation without registering its Bukkit deserializer.
        ConfigurationSerialization.registerClass(ItemStackMock.class);
        try {
            faction.getChestInventory().setItem(2, new ItemStack(Material.GOLD_INGOT, 4));
            Factions.getInstance().save(true);
            Faction restored = plugin.getBackend().createFactionsStore().load().get(faction.getId());
            Inventory chest = restored.getChestInventory();
            leader.openInventory(chest);
            assertTrue(leader.getOpenInventory().getTitle().contains("River"));
            assertEquals(Material.GOLD_INGOT, chest.getItem(2).getType());
            assertEquals(4, chest.getItem(2).getAmount());
        } finally {
            ConfigurationSerialization.unregisterClass(ItemStackMock.class);
        }
    }

    private PlayerMock openAsMember() {
        PlayerMock viewer = player("Bob", Permission.CHEST);
        member(viewer).setFaction(faction, false);
        member(viewer).setRole(Role.NORMAL);
        assertTrue(faction.setPermission(Role.NORMAL, PermissableAction.CHEST, Access.ALLOW));
        dispatch(viewer, "chest");
        assertSame(faction.getChestInventory(), viewer.getOpenInventory().getTopInventory());
        return viewer;
    }

    private InventoryDragEvent drag(PlayerMock viewer, ItemStack cursor, Map<Integer, ItemStack> slots) {
        InventoryDragEvent event = new InventoryDragEvent(viewer.getOpenInventory(), null, cursor, false, slots);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private FactionChestAction onlyAction() {
        List<FactionActionRecord> actions = Records.getInstance().getRecords(faction, FactionAction.CHEST);
        assertEquals(1, actions.size());
        return (FactionChestAction) actions.get(0);
    }

    private InventoryClickEvent click(int slot, ClickType click, InventoryAction action) {
        return click(leader, slot, click, action);
    }

    private InventoryClickEvent click(PlayerMock viewer, int slot, ClickType click, InventoryAction action) {
        InventoryClickEvent event = new InventoryClickEvent(viewer.getOpenInventory(),
                InventoryType.SlotType.CONTAINER, slot, click, action);
        server.getPluginManager().callEvent(event);
        return event;
    }
}
