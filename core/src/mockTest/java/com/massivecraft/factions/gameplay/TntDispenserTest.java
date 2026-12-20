package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Board;
import com.massivecraft.factions.FLocation;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.commands.tnt.CmdTntFill;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.menu.menus.TNTFillMenu;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.structure.Permission;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Dispenser;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.ChunkMock;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TntDispenserTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;
    private Inventory inventory;
    private Chunk chunk;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE);
        faction = create(leader, "Ember");
        Block block = leader.getLocation().getBlock();
        block.setType(Material.DISPENSER);
        Dispenser dispenser = (Dispenser) block.getState();
        inventory = dispenser.getInventory();
        Board.getInstance().setFactionAt(faction, new FLocation(leader));
        chunk = new ChunkMock(block.getWorld(), block.getX() >> 4, block.getZ() >> 4) {
            @Override
            public BlockState[] getTileEntities() {
                return new BlockState[]{dispenser};
            }
        };
    }

    private int transfer(boolean menu, int amount, boolean fill) {
        if (menu) {
            return new TNTFillMenu(leader) {
                @Override
                public List<Chunk> getChunks(Location location, int radius) {
                    return Collections.singletonList(chunk);
                }
            }.fillTNT(member(leader), leader.getLocation(), 5, amount, fill);
        }
        return new CmdTntFill() {
            @Override
            public List<Chunk> getChunks(Location location, int radius) {
                return Collections.singletonList(chunk);
            }
        }.fillTNT(member(leader), leader.getLocation(), 5, amount, fill);
    }

    @Test
    void strictFillNeedsOnlyTheMissingItems() {
        faction.depositTNT(1);
        inventory.setItem(0, new ItemStack(Material.TNT, 14));
        assertEquals(0, transfer(false, 16, true));
        assertEquals(1, transfer(false, 15, true));
        assertEquals(15, inventory.getItem(0).getAmount());
        assertEquals(0, faction.getTNT());
    }

    @ParameterizedTest
    @CsvSource({"LEFT, false", "RIGHT, false", "LEFT, true", "RIGHT, true"})
    void loweringTheRadiusLimitsAnOpenMenuEvenBeforeRefresh(ClickType click, boolean refresh) {
        faction.depositTNT(16);
        inventory.setItem(0, new ItemStack(Material.TNT, 4));
        leader.teleport(leader.getLocation().add(7, 0, 0));
        TNTFillMenu menu = new TNTFillMenu(leader) {
            @Override
            public List<Chunk> getChunks(Location location, int radius) {
                return Collections.singletonList(chunk);
            }
        };
        menu.displayMenu();
        click(menu, AtlasConfig.getInstance().getMenu().getTntRadiusSlot(), ClickType.LEFT);
        ConfigurationTestFiles.set(plugin, "menus.yml", "tntfill-settings.max-radius", 5);
        AtlasConfig.getInstance().reload();
        if (refresh) menu.menuUpdate().run();
        int slot = AtlasConfig.getInstance().getMenu().getTntFillSlot();
        click(menu, slot, click);
        assertEquals(16, faction.getTNT());
        assertEquals(4, inventory.getItem(0).getAmount());

        // Move within range without teleporting, which would close the open menu.
        leader.setLocation(leader.getLocation().subtract(5, 0, 0));
        click(menu, slot, click);
        assertEquals(click == ClickType.LEFT ? 15 : 17, faction.getTNT());
        assertEquals(click == ClickType.LEFT ? 5 : 3, inventory.getItem(0).getAmount());
    }

    private void click(TNTFillMenu menu, int slot, ClickType click) {
        assertTrue(menu.execute(slot, new InventoryClickEvent(leader.getOpenInventory(),
                InventoryType.SlotType.CONTAINER, slot, click, InventoryAction.PICKUP_ALL)));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void searchIncludesTheLastPartialChunkInBothDirections(boolean menu) {
        Location center = new Location(leader.getWorld(), 15.5, 70, -15.5);
        List<Chunk> chunks = menu ? new TNTFillMenu(leader).getChunks(center, 30)
                : new CmdTntFill().getChunks(center, 30);
        assertTrue(chunks.stream().anyMatch(c -> c.getX() == 2 && c.getZ() == -1));
        assertTrue(chunks.stream().anyMatch(c -> c.getX() == 0 && c.getZ() == -3));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void fillingDebitsOnlyAcceptedItems(boolean menu) {
        faction.depositTNT(128);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, new ItemStack(Material.STONE, 64));
        }
        assertEquals(0, transfer(menu, 64, true));
        assertEquals(128, faction.getTNT());
        inventory.setItem(0, new ItemStack(Material.TNT, 61));
        assertEquals(3, transfer(menu, 64, true));
        assertEquals(125, faction.getTNT());
        assertEquals(64, inventory.getItem(0).getAmount());
        assertEquals(Material.STONE, inventory.getItem(1).getType());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void returningOneStackPreservesIdenticalStacks(boolean menu) {
        inventory.setItem(0, new ItemStack(Material.TNT, 64));
        inventory.setItem(1, new ItemStack(Material.TNT, 64));
        assertEquals(64, transfer(menu, 64, false));
        assertNull(inventory.getItem(0));
        assertEquals(new ItemStack(Material.TNT, 64), inventory.getItem(1));
        assertEquals(64, faction.getTNT());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void returningTntStopsAtTheStorageLimit(boolean menu) {
        int capacity = faction.getUpgrade(UpgradeType.TNT_STORAGE).getExpansion();
        faction.depositTNT(capacity - 3);
        inventory.setItem(0, new ItemStack(Material.TNT, 64));
        assertEquals(3, transfer(menu, 64, false));
        assertEquals(0, transfer(menu, 1, false));
        assertEquals(61, inventory.getItem(0).getAmount());
        assertEquals(capacity, faction.getTNT());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void commandTopsUpButMenuAddsTheSelectedAmount(boolean menu) {
        faction.depositTNT(64);
        inventory.setItem(0, new ItemStack(Material.TNT, 7));
        int expected = menu ? 16 : 9;
        assertEquals(expected, transfer(menu, 16, true));
        assertEquals(7 + expected, inventory.getItem(0).getAmount());
        assertEquals(64 - expected, faction.getTNT());
        assertEquals(1, transfer(menu, 1, false));
        assertEquals(6 + expected, inventory.getItem(0).getAmount());
        assertEquals(65 - expected, faction.getTNT());
    }
}
