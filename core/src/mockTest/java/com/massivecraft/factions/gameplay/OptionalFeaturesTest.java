package com.massivecraft.factions.gameplay;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.GameplayTest;
import com.massivecraft.factions.commands.misc.FactionRanking;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.databases.Cache;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.integration.placeholders.ClipPlaceholderAPIManager;
import com.massivecraft.factions.menu.Menu;
import com.massivecraft.factions.menu.MenuType;
import com.massivecraft.factions.modules.upgrades.UpgradeType;
import com.massivecraft.factions.structure.Permission;
import com.massivecraft.factions.tasks.FactionTopUpdate;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OptionalFeaturesTest extends GameplayTest {

    private PlayerMock leader;
    private Faction faction;

    @BeforeEach
    void setUp() {
        leader = player("Alice", Permission.CREATE, Permission.MENU);
        faction = create(leader, "Ember");
        leader.setOp(true);
        messages(leader);
    }

    private void disable(String key) {
        ConfigurationTestFiles.set(plugin, "factions.yml", key, false);
    }

    private void disableMenu(String section) {
        ConfigurationTestFiles.set(plugin, "menus.yml", section + "-settings.enabled", false);
    }

    @Test
    void switchesCoverAliasesChildCommandsAndTabSuggestionsEvenForOperators() {
        for (String option : List.of("missions", "strikes", "chest", "wand", "inventory-see", "base-region",
                "tnt-vault", "wild", "corners", "spawner-monitor", "low-power", "reserve", "announcements")) {
            disable("commands." + option);
        }
        disable("factiontop-settings.enabled");
        disableMenu("raidtimer");
        disableMenu("shield");
        disableMenu("upgrade");
        AtlasConfig.getInstance().reload();

        for (String command : List.of("mission", "strike give Ember reason", "strikes info", "chest", "wands give",
                "inventory Alice", "setregion 1", "tnt add Ember 2", "tnt fill", "wild", "corner", "spawners",
                "lowpower", "reserve Ember Alice", "broadcast test", "top update", "ptop", "raidtimer",
                "raidinfo", "rcontrol", "shield", "lockshield", "resetshield Ember", "upgrade")) {
            dispatch(leader, command);
            String result = messages(leader);
            assertTrue(result.contains("currently disabled"), command + " returned " + result);
        }
        assertTrue(faction.getStrikes().isEmpty());
        assertEquals(0, faction.getTNT());
        assertTrue(plugin.getBaseCommand().onTabComplete(leader, null, "f", new String[]{"strikes", ""}).isEmpty());
        List<String> visible = plugin.getBaseCommand().onTabComplete(leader, null, "f", new String[]{""});
        assertFalse(visible.contains("mission"));
        assertTrue(visible.contains("menu"));
        dispatch(leader, "menu");
        Menu dashboard = Menu.getMenu(leader);
        assertEquals(MenuType.DASHBOARD, dashboard.getType());
        for (int slot : List.of(12, 14, 21)) assertFalse(dashboard.execute(slot, null));
    }

    @Test
    void aDisabledMissionCannotBeAssignedByAnAlreadyRunningSpin() {
        dispatch(leader, "mission");
        Menu menu = Menu.getMenu(leader);
        assertEquals(MenuType.MISSION, menu.getType());
        assertTrue(menu.execute(AtlasConfig.getInstance().getMenu().getMissionRandomSlot(), null));
        disable("commands.missions");
        AtlasConfig.getInstance().reload();
        ticks(150);
        assertNull(faction.getMissionStatus());
        assertNull(faction.getMissionType());
    }

    @Test
    void disabledShieldsIgnoreOldConfirmationsAndPreserveTheSchedule() {
        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.toggles.shields_lock", true);
        AtlasConfig.getInstance().reload();
        faction.setShieldStart(2);
        faction.setShieldEnd(7);
        faction.setShieldActive(true);
        dispatch(leader, "shield");
        assertTrue(Menu.getMenu(leader).execute(0, null));
        Menu confirm = Menu.getMenu(leader);
        assertEquals(MenuType.CONFIRM_DENY, confirm.getType());
        disableMenu("shield");
        AtlasConfig.getInstance().reload();
        assertTrue(confirm.execute(0, null));
        assertFalse(faction.isShieldActive());
        assertEquals(2, faction.getShieldStart());
        assertEquals(7, faction.getShieldEnd());
        assertEquals(-1, faction.getPendingShieldStart());
    }

    @Test
    void disablingRaidTimersLetsExistingPairsExpireWithoutRenewal() {
        Faction attacker = Factions.getInstance().createFaction();
        faction.startRaidTimer(attacker);
        assertTrue(faction.isRaidTimerActive());
        long start = faction.getRaidTimer();
        disableMenu("raidtimer");
        AtlasConfig.getInstance().reload();
        advance(Duration.ofMinutes(1));
        faction.resetRaidTimerStart();
        assertEquals(start, faction.getRaidTimer());
        ticks(20);
        assertTrue(faction.isRaidTimerActive());
        assertTrue(attacker.isCurrentlyRaiding());
        assertEquals(attacker, faction.getRaider());
        assertEquals(faction, attacker.getRaiding());
        advance(Duration.ofMinutes(29).minusSeconds(1));
        ticks(20);
        assertFalse(faction.isRaidTimerActive());
        assertFalse(attacker.isCurrentlyRaiding());
        faction.startRaidTimer(attacker);
        assertFalse(faction.isRaidTimerActive());
    }

    @Test
    void disabledTopSkipsScanningAndKeepsThePreviousValue() {
        ValueData.get(faction.getId()).setLastCheckValue(1234);
        ValueData.setPosition(1, faction.getTag());
        ClipPlaceholderAPIManager placeholders = new ClipPlaceholderAPIManager();
        assertEquals("Ember", placeholders.onRequest(leader, "faction_position_1"));
        disable("factiontop-settings.enabled");
        AtlasConfig.getInstance().reload();
        assertEquals("N/A", placeholders.onRequest(leader, "faction_position_1"));
        assertEquals("0", placeholders.onRequest(leader, "faction_value_total"));
        FactionTopUpdate.start();
        ticks(30);
        assertFalse(Cache.getInstance().isFactionTopUpdating());
        assertNull(FactionRanking.verifiedLeader());
        assertEquals(1234, ValueData.get(faction.getId()).getLastCheckValue());
    }

    @Test
    void individualSwitchesPreventPayingForUnavailableUpgrades() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "upgrade-settings.vault", false);
        faction.addPoints(10000);
        disable("commands.chest");
        disable("commands.tnt-vault");
        disable("commands.alt");
        disable("commands.raidclaims");
        disableMenu("shield");
        AtlasConfig.getInstance().reload();
        dispatch(leader, "upgrades");
        Menu upgrades = Menu.getMenu(leader);
        assertEquals(MenuType.FACTION_UPGRADE, upgrades.getType());
        for (int slot : List.of(19, 16, 20, 22, 24)) {
            boolean clickable = upgrades.execute(slot, null);
            assertEquals(10000, faction.getPoints(), "Charged for disabled slot " + slot);
            assertFalse(clickable, "Disabled slot " + slot);
        }
        assertTrue(upgrades.execute(25, null));
        assertEquals(1, faction.getUpgrade(UpgradeType.WARPS).getLevel());
        int remaining = faction.getPoints();
        assertTrue(remaining < 10000);

        disable("commands.warp");
        disable("commands.faction-shields");
        ConfigurationTestFiles.set(plugin, "menus.yml", "shield-settings.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.chest", true);
        AtlasConfig.getInstance().reload();
        assertTrue(upgrades.execute(25, null));
        assertEquals(remaining, faction.getPoints());
        upgrades.menuUpdate().run();
        assertFalse(upgrades.execute(25, null));
        dispatch(leader, "upgrades");
        Menu reopened = Menu.getMenu(leader);
        assertFalse(reopened.execute(25, null));
        assertFalse(reopened.execute(24, null));
        assertEquals(1, faction.getUpgrade(UpgradeType.WARPS).getLevel());
        assertTrue(reopened.execute(19, null));
        assertEquals(1, faction.getUpgrade(UpgradeType.CHEST_STORAGE).getLevel());
    }

    @Test
    void disablingUpgradesKeepsPurchasedChestCapacityAndItems() {
        ConfigurationTestFiles.set(plugin, "menus.yml", "upgrade-settings.vault", false);
        AtlasConfig.getInstance().reload();
        faction.addPoints(1000000);
        dispatch(leader, "upgrades");
        Menu upgrades = Menu.getMenu(leader);
        assertEquals(MenuType.FACTION_UPGRADE, upgrades.getType());
        faction.setUpgrade(UpgradeType.CHEST_STORAGE, 1);
        int lastSlot = faction.getChestInventory().getSize() - 1;
        faction.getChestInventory().setItem(lastSlot, new ItemStack(Material.DIAMOND));
        disableMenu("upgrade");
        AtlasConfig.getInstance().reload();
        assertTrue(upgrades.execute(25, null));
        assertEquals(1000000, faction.getPoints());
        assertEquals(0, faction.getUpgrade(UpgradeType.WARPS).getLevel());
        assertEquals(1, faction.getUpgrade(UpgradeType.CHEST_STORAGE).getLevel());
        assertEquals(Material.DIAMOND, faction.getChestInventory().getItem(lastSlot).getType());
    }
}
