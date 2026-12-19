package com.massivecraft.factions.listeners;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.Records;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.modules.records.FactionAction;
import com.massivecraft.factions.modules.records.FactionChestAction;
import com.massivecraft.factions.structure.FactionChest;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class FactionChestTransactions {

    private static final int PLAYER_STORAGE_SLOTS = 36;

    private final ConcurrentMap<FactionChest, Runnable> pendingBundleClicks = new ConcurrentHashMap<>();

    static ItemStack incomingItem(InventoryClickEvent event, Player player) {
        if (event.getClickedInventory().getType() == InventoryType.PLAYER) {
            return event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY ? event.getCurrentItem() : null;
        }
        switch (event.getAction()) {
            case HOTBAR_SWAP:
                return hotbar(event, player.getInventory());
            case SWAP_WITH_CURSOR:
            case PLACE_ONE:
            case PLACE_SOME:
            case PLACE_ALL:
                return event.getCursor();
            default:
                // Bundle actions are absent from the legacy API.
                String action = event.getAction().name();
                return "PLACE_ALL_INTO_BUNDLE".equals(action) || "PLACE_SOME_INTO_BUNDLE".equals(action)
                        ? event.getCursor() : null;
        }
    }

    static boolean touchesChest(InventoryDragEvent event) {
        int size = event.getInventory().getSize();
        for (int slot : event.getRawSlots()) {
            if (slot >= 0 && slot < size) return true;
        }
        return false;
    }

    void record(InventoryDragEvent event, FactionChest holder, Player player) {
        finishBundleClick(holder);
        Inventory chest = event.getInventory();
        int moved = 0;
        // Drag results are final stack sizes, including any items already in those slots.
        for (Map.Entry<Integer, ItemStack> entry : event.getNewItems().entrySet()) {
            int slot = entry.getKey();
            if (slot < 0 || slot >= chest.getSize()) continue;
            moved += Math.max(0, amount(entry.getValue()) - amount(chest.getItem(slot)));
        }
        log(holder.getFaction(), player, true, event.getOldCursor(), moved);
    }

    // Bukkit fires the click before applying it, so both inventories still contain the original stacks.
    void record(InventoryClickEvent event, FactionChest holder, Player player) {
        finishBundleClick(holder);
        Faction faction = holder.getFaction();
        Inventory chest = event.getInventory();
        boolean fromPlayer = event.getClickedInventory().getType() == InventoryType.PLAYER;
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        InventoryAction action = event.getAction();

        if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            Inventory destination = fromPlayer ? chest : player.getInventory();
            log(faction, player, fromPlayer, current, transferable(current, destination));
            return;
        }
        if (action == InventoryAction.COLLECT_TO_CURSOR) {
            log(faction, player, false, cursor, collectedFromChest(cursor, chest, player.getInventory()));
            return;
        }
        if (fromPlayer) return;

        switch (action) {
            case PICKUP_ALL:
            case DROP_ALL_SLOT:
            case HOTBAR_MOVE_AND_READD:
                log(faction, player, false, current, amount(current));
                break;
            case PICKUP_HALF:
                log(faction, player, false, current, (amount(current) + 1) / 2);
                break;
            case PICKUP_ONE:
            case DROP_ONE_SLOT:
                log(faction, player, false, current, 1);
                break;
            case PICKUP_SOME:
                log(faction, player, false, current, space(current, cursor, player.getInventory()));
                break;
            case PLACE_ONE:
            case PLACE_SOME:
            case PLACE_ALL:
                int capacity = space(cursor, current, chest);
                log(faction, player, true, cursor, action == InventoryAction.PLACE_ONE ? Math.min(1, capacity) : capacity);
                break;
            case HOTBAR_SWAP:
            case SWAP_WITH_CURSOR:
                ItemStack incoming = incomingItem(event, player);
                log(faction, player, false, current, amount(current));
                log(faction, player, true, incoming, amount(incoming));
                break;
            default:
                recordBundleClick(event, holder, player);
                break;
        }
    }

    // A second viewer can change the same slot before the next tick. Finish the previous
    // transaction while the next event still exposes its pre-click state.
    void finishBundleClick(FactionChest holder) {
        Runnable pending = pendingBundleClicks.remove(holder);
        if (pending != null) pending.run();
    }

    private void recordBundleClick(InventoryClickEvent event, FactionChest holder, Player player) {
        String action = event.getAction().name();
        boolean chestBundle;
        switch (action) {
            case "PLACE_ALL_INTO_BUNDLE":
            case "PLACE_SOME_INTO_BUNDLE":
            case "PICKUP_FROM_BUNDLE":
                chestBundle = true;
                break;
            case "PICKUP_ALL_INTO_BUNDLE":
            case "PICKUP_SOME_INTO_BUNDLE":
            case "PLACE_FROM_BUNDLE":
                chestBundle = false;
                break;
            default:
                return;
        }

        // The event does not expose the selected item or the exact partial transfer.
        // Measure the chest side only, even if the cursor has since changed or the view closed.
        int slot = event.getSlot();
        boolean deposit = action.startsWith("PLACE_");
        Map<ItemStack, Integer> before = contents(event.getCurrentItem(), chestBundle);
        Runnable measure = () -> {
            Map<ItemStack, Integer> after = contents(holder.getInventory().getItem(slot), chestBundle);
            Map<ItemStack, Integer> larger = deposit ? after : before;
            Map<ItemStack, Integer> smaller = deposit ? before : after;
            larger.forEach((item, count) -> log(holder.getFaction(), player, deposit, item,
                    count - smaller.getOrDefault(item, 0)));
        };
        pendingBundleClicks.put(holder, measure);
        FactionsPlugin.getInstance().getTaskScheduler().runForEntityDelayed(
                "chest-bundle-" + player.getUniqueId(), player, 1L, () -> {
                    if (pendingBundleClicks.remove(holder, measure)) measure.run();
                });
    }

    private static Map<ItemStack, Integer> contents(ItemStack slot, boolean chestBundle) {
        if (amount(slot) == 0) return Collections.emptyMap();
        List<ItemStack> stacks = chestBundle ? Compatibility.get().getBundleItems(slot) : Collections.singletonList(slot);
        Map<ItemStack, Integer> counts = new HashMap<>();
        for (ItemStack stack : stacks) {
            // Compare quantities separately while retaining names, enchantments and other item metadata.
            ItemStack key = stack.clone();
            key.setAmount(1);
            counts.merge(key, stack.getAmount(), Integer::sum);
        }
        return counts;
    }

    private static ItemStack hotbar(InventoryClickEvent event, PlayerInventory inventory) {
        int button = event.getHotbarButton();
        if (button >= 0 && button < 9) return inventory.getItem(button);
        // The offhand slot and click type are absent from the 1.8 API.
        if ("SWAP_OFFHAND".equals(event.getClick().name()) && inventory.getSize() > 40) return inventory.getItem(40);
        return null;
    }

    private static int transferable(ItemStack stack, Inventory destination) {
        int size = destination instanceof PlayerInventory ? PLAYER_STORAGE_SLOTS : destination.getSize();
        int remaining = amount(stack);
        for (int slot = 0; slot < size && remaining > 0; slot++) {
            remaining -= Math.min(remaining, space(stack, destination.getItem(slot), destination));
        }
        return amount(stack) - remaining;
    }

    private static int space(ItemStack incoming, ItemStack existing, Inventory inventory) {
        if (amount(incoming) == 0 || (amount(existing) > 0 && !incoming.isSimilar(existing))) return 0;
        int limit = Math.min(incoming.getMaxStackSize(), inventory.getMaxStackSize());
        return Math.min(amount(incoming), Math.max(0, limit - amount(existing)));
    }

    private static int collectedFromChest(ItemStack cursor, Inventory chest, PlayerInventory inventory) {
        if (amount(cursor) == 0) return 0;
        int remaining = cursor.getMaxStackSize() - cursor.getAmount();
        int collected = 0;
        // Double-click collects partial stacks from both inventories before taking full stacks.
        for (int pass = 0; pass < 2 && remaining > 0; pass++) {
            for (int slot = 0; slot < chest.getSize() + PLAYER_STORAGE_SLOTS && remaining > 0; slot++) {
                boolean inChest = slot < chest.getSize();
                ItemStack stack = inChest ? chest.getItem(slot) : inventory.getItem(slot - chest.getSize());
                if (amount(stack) == 0 || !cursor.isSimilar(stack)) continue;
                if ((stack.getAmount() == stack.getMaxStackSize()) != (pass == 1)) continue;
                int taken = Math.min(remaining, stack.getAmount());
                if (inChest) collected += taken;
                remaining -= taken;
            }
        }
        return collected;
    }

    private static int amount(ItemStack stack) {
        return stack == null || stack.getType() == Material.AIR ? 0 : stack.getAmount();
    }

    private static void log(Faction faction, Player player, boolean deposit, ItemStack stack, int moved) {
        // Collection and creative drags can transfer more than the initial cursor stack.
        if (moved <= 0 || amount(stack) == 0) return;
        ItemStack transfer = stack.clone();
        transfer.setAmount(moved);
        Records.getInstance().addRecord(faction, FactionAction.CHEST, new FactionChestAction(player, deposit, transfer));
    }
}
