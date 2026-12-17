package com.massivecraft.factions;

import com.massivecraft.factions.integration.economy.EconomyHook;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryHook;
import com.massivecraft.factions.integration.combat.CombatHook;
import com.massivecraft.factions.integration.placeholders.ClipPlaceholderAPIManager;
import com.massivecraft.factions.integration.essentials.EssentialsHook;
import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.IntegrationState;
import com.massivecraft.factions.integration.permissions.PermissionHook;
import com.massivecraft.factions.integration.placeholders.PlaceholderHook;
import com.massivecraft.factions.integration.printer.PrinterHook;
import com.massivecraft.factions.integration.regions.RegionHook;
import com.massivecraft.factions.integration.spawners.SpawnerHook;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.config.ConfigurationTestFiles;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.config.settings.FlySettings;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.databases.MiscData;
import com.massivecraft.factions.databases.ValueData;
import com.massivecraft.factions.integration.economy.EconomyDisabled;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.lifecycle.LifecycleResources;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.persist.MemoryFPlayer;
import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.util.ItemBuilder;
import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.tasks.AutoSave;
import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactionsPluginMockLifecycleTest {

    private ServerMock server;
    private FactionsPlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void pluginEnablesManagersAndRootCommandWithJsonStorage() {
        plugin = MockBukkit.load(FactionsPlugin.class);
        PluginCommand command = plugin.getCommand("factions");

        assertTrue(plugin.isEnabled());
        assertSame(plugin, FactionsPlugin.getInstance());
        assertEquals("AtlasFactions", AtlasConfig.getInstance().getPlugin().getPluginName());
        assertTrue(AtlasConfig.getInstance().getFly().isEnabled());
        assertEquals(4, AtlasConfig.getInstance().getFly().getParticles().size());
        assertFalse(AtlasConfig.getInstance().getRaid().getPhases().isEmpty());
        assertEquals("JSON", plugin.getBackend().getName());
        assertInstanceOf(EconomyDisabled.class, EconomyHook.getInstance());
        assertNotNull(Factions.getInstance());
        assertNotNull(FPlayers.getInstance());
        assertNotNull(Board.getInstance());
        assertNotNull(command);
        assertNotNull(command.getExecutor());
        assertNotNull(command.getTabCompleter());
        assertEquals("factions", command.getName());
        assertTrue(command.getAliases().contains("f"));
        assertTrue(server.getPluginManager().isPluginEnabled(plugin));
        assertEquals(LifecycleResources.State.RUNNING, plugin.getLifecycle().getState());
        assertTrue(plugin.getTaskScheduler().getActiveTaskCount() > 0);
        assertTrue(plugin.getManagedExecutors().isAccepting());
        assertTrue(plugin.getPersist().isAccepting());
        assertTrue(Compatibility.isInstalled());
        assertTrue(Platform.isInstalled());
        assertEquals("Modern", Compatibility.get().getDistribution());
        assertTrue(Platform.get().getLayers().contains("bukkit"));
        assertEquals(IntegrationState.ABSENT, RegionHook.getStatus().getState());
        assertFalse(RegionHook.getStatus().isActive());
        assertEquals(IntegrationState.ABSENT, PermissionHook.getStatus().getState());
        assertNotNull(PermissionHook.getInstance());
        assertEquals(IntegrationState.ABSENT, EconomyHook.getStatus().getState());
        assertFalse(EconomyHook.getStatus().isActive());
        assertEquals(IntegrationState.ABSENT, CombatHook.getStatus().getState());
        assertFalse(CombatHook.getStatus().isActive());
        assertEquals(IntegrationState.ABSENT, PlaceholderHook.getStatus().getState());
        assertFalse(PlaceholderHook.getStatus().isActive());
        assertEquals(IntegrationState.ABSENT, EssentialsHook.getStatus().getState());
        assertFalse(EssentialsHook.getStatus().isActive());
        assertEquals(IntegrationState.ABSENT, SpawnerHook.getStatus().getState());
        assertFalse(SpawnerHook.getStatus().isActive());
        assertEquals(IntegrationState.ABSENT, BlockHistoryHook.getStatus().getState());
        assertFalse(BlockHistoryHook.getStatus().isActive());
        assertEquals(IntegrationState.ABSENT, PrinterHook.getStatus().getState());
        assertFalse(PrinterHook.getStatus().isActive());

        ConsoleCommandSenderMock console = server.getConsoleSender();
        assertTrue(server.dispatchCommand(console, "f version"));
        assertEquals("AtlasFactions", console.nextMessage());
        assertNotNull(console.nextMessage());

        assertTrue(server.dispatchCommand(console, "f health"));
        List<String> healthMessages = drainMessages(console);
        assertTrue(healthMessages.stream().anyMatch(message -> message.contains("AtlasFactions Health")));
        assertTrue(healthMessages.stream().anyMatch(message -> message.contains("Overall: HEALTHY")));
        assertTrue(healthMessages.stream().anyMatch(message -> message.contains("Backend: JSON")));
        assertTrue(healthMessages.stream().anyMatch(message -> message.contains("Adapter:")));
        assertTrue(healthMessages.stream().anyMatch(message -> message.contains("permissions:")));

        assertTrue(server.dispatchCommand(console, "f save"));
        assertEquals("Factions saved to disk!", console.nextMessage());

        server.getPluginManager().disablePlugin(plugin);

        assertFalse(plugin.isEnabled());
        assertEquals(LifecycleResources.State.STOPPED, plugin.getLifecycle().getState());
        assertEquals(0, plugin.getTaskScheduler().getActiveTaskCount());
        assertFalse(plugin.getManagedExecutors().isAccepting());
        assertFalse(plugin.getPersist().isAccepting());
        assertFalse(Compatibility.isInstalled());
        assertFalse(Platform.isInstalled());
        assertThrows(IllegalStateException.class, AtlasConfig::getInstance);
        assertThrows(IllegalStateException.class, ItemLibrary::getInstance);
        assertEquals(IntegrationState.NOT_INITIALIZED, RegionHook.getStatus().getState());
        assertEquals(IntegrationState.NOT_INITIALIZED, PermissionHook.getStatus().getState());
        assertEquals(IntegrationState.NOT_INITIALIZED, EconomyHook.getStatus().getState());
        assertEquals(IntegrationState.NOT_INITIALIZED, CombatHook.getStatus().getState());
        assertEquals(IntegrationState.NOT_INITIALIZED, PlaceholderHook.getStatus().getState());
        assertEquals(IntegrationState.NOT_INITIALIZED, EssentialsHook.getStatus().getState());
        assertEquals(IntegrationState.NOT_INITIALIZED, SpawnerHook.getStatus().getState());
        assertEquals(IntegrationState.NOT_INITIALIZED, BlockHistoryHook.getStatus().getState());
        assertEquals(IntegrationState.NOT_INITIALIZED, PrinterHook.getStatus().getState());
        assertThrows(IllegalStateException.class, Factions::getInstance);
        assertThrows(IllegalStateException.class, FPlayers::getInstance);
        assertThrows(
                IllegalStateException.class,
                () -> AsyncExecutor.runWorker("after-disable", () -> {
                })
        );
    }

    @Test
    void repeatedAutosavesKeepLiveSettingsRankingsAndHomeTimes() {
        plugin = MockBukkit.load(FactionsPlugin.class);
        UUID player = UUID.randomUUID();
        double previousMax = Conf.powerPlayerMax;
        String previousTag = ValueData.getPosition(1);
        try {
            Conf.powerPlayerMax = 80;
            ValueData.setPosition(1, "Old");
            MiscData.markHome(player, "mine", 100L);
            Conf.save();
            ValueData.save();
            MiscData.save();

            Conf.powerPlayerMax = 120;
            ValueData.setPosition(1, "New");
            MiscData.markHome(player, "mine", 200L);
            AutoSave autoSave = new AutoSave();
            for (int i = 0; i < 2; i++) {
                autoSave.run();
                // A synchronous write behind the autosave waits for all earlier jobs.
                Factions.getInstance().save(true);
                assertEquals(120, Conf.powerPlayerMax);
                assertEquals("New", ValueData.getPosition(1));
                assertEquals(200L, MiscData.getHomeDetectedAt(player, "mine"));
            }

            Conf.powerPlayerMax = 10;
            ValueData.setPosition(1, null);
            MiscData.removeHome(player, "mine");
            Conf.load();
            ValueData.load();
            MiscData.load();
            assertEquals(120, Conf.powerPlayerMax);
            assertEquals("New", ValueData.getPosition(1));
            assertEquals(200L, MiscData.getHomeDetectedAt(player, "mine"));
        } finally {
            Conf.powerPlayerMax = previousMax;
            ValueData.setPosition(1, previousTag);
            MiscData.removeHome(player, "mine");
        }
    }

    @Test
    void storageCheckRepairsInvalidPlayerAndOrphanedClaimWithoutRemovingValidClaims() throws Exception {
        plugin = MockBukkit.load(FactionsPlugin.class);
        PlayerMock player = server.addPlayer("BrokenFactionReference");
        FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);
        Faction faction = Factions.getInstance().createFaction();
        FLocation validClaim = new FLocation(player.getWorld().getName(), 4, 7);
        FLocation orphanedClaim = new FLocation(player.getWorld().getName(), 5, 7);

        fPlayer.setFaction(faction, false);
        Board.getInstance().setFactionAt(faction, validClaim);
        Board.getInstance().setIdAt("missing-faction", orphanedClaim);

        Field factionId = MemoryFPlayer.class.getDeclaredField("factionId");
        factionId.setAccessible(true);
        factionId.set(fPlayer, "missing-faction");

        plugin.runStorageChecks();

        assertSame(fPlayer, FPlayers.getInstance().getById(fPlayer.getId()));
        assertEquals("0", fPlayer.getFactionId());
        assertFalse(faction.getFPlayers().contains(fPlayer));
        assertEquals(faction.getId(), Board.getInstance().getIdAt(validClaim));
        assertEquals("0", Board.getInstance().getIdAt(orphanedClaim));
    }

    @Test
    void pluginSettingsReloadIntoMemoryAndRestoreMissingDefaults() {
        plugin = MockBukkit.load(FactionsPlugin.class);

        ConfigurationTestFiles.set(plugin, "config.yml", "plugin-name", "Custom Factions");
        ConfigurationTestFiles.set(plugin, "config.yml", "license-key", "test-license");
        ConfigurationTestFiles.set(plugin, "menus.yml", "fly-settings.enabled", false);
        ConfigurationTestFiles.set(plugin, "factions.yml", "factiontop-settings.chunks-per-tick", 12);
        AtlasConfig.getInstance().reload();

        assertEquals("Custom Factions", AtlasConfig.getInstance().getPlugin().getPluginName());
        assertFalse(AtlasConfig.getInstance().getFly().isEnabled());
        assertEquals(12, AtlasConfig.getInstance().getFactionTop().getChunksPerTick());

        assertFalse(YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "config.yml")).contains("license-key"));

        ConfigurationTestFiles.set(plugin, "config.yml", "plugin-name", null);
        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.hcf-enabled", null);
        AtlasConfig.getInstance().reload();

        assertEquals("AtlasFactions", AtlasConfig.getInstance().getPlugin().getPluginName());

        File configFile = new File(plugin.getDataFolder(), "config.yml");
        YamlConfiguration saved = YamlConfiguration.loadConfiguration(configFile);
        assertEquals("AtlasFactions", saved.getString("plugin-name"));
        assertFalse(saved.contains("license-key"));
        File factionsFile = new File(plugin.getDataFolder(), "factions.yml");
        YamlConfiguration factions = YamlConfiguration.loadConfiguration(factionsFile);
        assertFalse(factions.getBoolean("faction-settings.hcf-enabled"));
    }

    @Test
    void versionCommandUsesConfiguredPluginName() {
        plugin = MockBukkit.load(FactionsPlugin.class);
        ConfigurationTestFiles.set(plugin, "config.yml", "plugin-name", "Custom Factions");
        AtlasConfig.getInstance().reload();

        ConsoleCommandSenderMock console = server.getConsoleSender();
        assertTrue(server.dispatchCommand(console, "f version"));
        assertEquals("Custom Factions", console.nextMessage());
        assertNotNull(console.nextMessage());
    }

    @Test
    void settingsReloadPublishesANewGenerationWithoutChangingCapturedSettings() {
        plugin = MockBukkit.load(FactionsPlugin.class);

        ConfigurationTestFiles.set(plugin, "menus.yml", "fly-settings.enabled", false);
        ConfigurationTestFiles.set(plugin, "factions.yml", "factiontop-settings.chunks-per-tick", 12);
        ConfigurationTestFiles.set(
                plugin,
                "menus.yml",
                "raidtimer-settings.raid-timer-end",
                Arrays.asList("old one", "old two")
        );
        AtlasConfig.getInstance().reload();

        FlySettings capturedFly = AtlasConfig.getInstance().getFly();
        FactionTopSettings capturedFactionTop = AtlasConfig.getInstance().getFactionTop();
        RaidSettings capturedRaid = AtlasConfig.getInstance().getRaid();

        ConfigurationTestFiles.set(plugin, "menus.yml", "fly-settings.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "factiontop-settings.chunks-per-tick", 24);
        ConfigurationTestFiles.set(
                plugin,
                "menus.yml",
                "raidtimer-settings.raid-timer-end",
                Arrays.asList("new one", "new two")
        );
        AtlasConfig.getInstance().reload();

        assertFalse(capturedFly.isEnabled());
        assertEquals(12, capturedFactionTop.getChunksPerTick());
        assertEquals(Arrays.asList("old one", "old two"), capturedRaid.getEndMessages());
        assertTrue(AtlasConfig.getInstance().getFly().isEnabled());
        assertEquals(24, AtlasConfig.getInstance().getFactionTop().getChunksPerTick());
        assertEquals(
                Arrays.asList("new one", "new two"),
                AtlasConfig.getInstance().getRaid().getEndMessages()
        );
        assertNotSame(capturedFly, AtlasConfig.getInstance().getFly());
        assertNotSame(capturedFactionTop, AtlasConfig.getInstance().getFactionTop());
        assertNotSame(capturedRaid, AtlasConfig.getInstance().getRaid());
    }

    @Test
    void reloadReconfiguresOnlyChangedRepeatingTasks() {
        plugin = MockBukkit.load(FactionsPlugin.class);

        TaskScheduler.TaskHandle originalFactionTop = plugin.getFactionTopTask();
        TaskScheduler.TaskHandle originalFlyControl = plugin.getFlyControlTask();
        TaskScheduler.TaskHandle originalFlyParticles = plugin.getFlyParticleTask();

        assertNotNull(originalFactionTop);
        assertNotNull(originalFlyControl);
        assertNotNull(originalFlyParticles);

        ConfigurationTestFiles.set(
                plugin,
                "factions.yml",
                "factiontop-settings.update-interval",
                900_000L
        );
        ConfigurationTestFiles.set(plugin, "menus.yml", "fly-settings.enabled", false);

        assertTrue(server.dispatchCommand(server.getConsoleSender(), "f reload"));
        assertTrue(originalFactionTop.isCancelled());
        assertTrue(originalFlyControl.isCancelled());
        assertTrue(originalFlyParticles.isCancelled());
        assertNotSame(originalFactionTop, plugin.getFactionTopTask());
        assertNull(plugin.getFlyControlTask());
        assertNull(plugin.getFlyParticleTask());
        assertEquals(900_000L, AtlasConfig.getInstance().getFactionTop().getUpdateIntervalMillis());

        TaskScheduler.TaskHandle unchangedFactionTop = plugin.getFactionTopTask();
        assertTrue(server.dispatchCommand(server.getConsoleSender(), "f reload"));
        assertSame(unchangedFactionTop, plugin.getFactionTopTask());

        ConfigurationTestFiles.set(plugin, "menus.yml", "fly-settings.enabled", true);
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.fly-particles", false);

        assertTrue(server.dispatchCommand(server.getConsoleSender(), "f reload"));
        assertNotNull(plugin.getFlyControlTask());
        assertNull(plugin.getFlyParticleTask());

        TaskScheduler.TaskHandle unchangedFlyControl = plugin.getFlyControlTask();
        ConfigurationTestFiles.set(plugin, "factions.yml", "commands.fly-particles", true);

        assertTrue(server.dispatchCommand(server.getConsoleSender(), "f reload"));
        assertSame(unchangedFlyControl, plugin.getFlyControlTask());
        assertNotNull(plugin.getFlyParticleTask());
    }

    @Test
    void itemLibraryCreatesDetachedItemsAndAppliesPlaceholders() {
        plugin = MockBukkit.load(FactionsPlugin.class);
        ItemLibrary library = ItemLibrary.getInstance();

        ItemStack first = library.create(ItemIcons.NEXT_PAGE);
        ItemStack second = library.create(ItemIcons.NEXT_PAGE);

        assertTrue(library.contains(ItemIcons.NEXT_PAGE));
        assertTrue(library.contains(ItemIcons.ALT_MENU_PLAYER));
        assertTrue(library.contains(ItemIcons.ALT_MENU_TELEPORT_CONFIRM));
        assertTrue(library.contains(ItemIcons.ALT_MENU_KICK_CONFIRM));
        assertEquals(Material.PAPER, first.getType());
        assertEquals(Material.PAPER, second.getType());
        first.setAmount(32);
        assertEquals(1, second.getAmount());

        ItemStack base = new ItemStack(Material.PAPER);
        ItemStack playerItem = library.create(
                ItemIcons.ALT_MENU_PLAYER,
                base,
                new Refactor("<player>", "ExamplePlayer")
        );

        assertEquals(Material.PAPER, playerItem.getType());
        assertTrue(playerItem.getItemMeta().getDisplayName().contains("ExamplePlayer"));
        assertFalse(base.getItemMeta().hasDisplayName());
    }

    @Test
    void itemLibraryReloadsDefinitionsAndRestoresMissingDefaults() {
        plugin = MockBukkit.load(FactionsPlugin.class);
        ItemStack original = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);

        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.title", "&dReloaded Button");
        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.material", "STONE");
        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.data", 0);
        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.url", "");
        AtlasConfig.getInstance().reload();

        ItemStack reloaded = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);
        assertEquals(Material.PAPER, original.getType());
        assertEquals(Material.STONE, reloaded.getType());
        assertTrue(reloaded.getItemMeta().getDisplayName().contains("Reloaded Button"));

        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button", null);
        AtlasConfig.getInstance().reload();

        ItemStack restored = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);
        assertEquals(Material.PAPER, restored.getType());
        assertTrue(restored.getItemMeta().getDisplayName().contains("Next Page"));
    }

    @Test
    @SuppressWarnings("deprecation")
    void legacyItemBuilderBridgesUseCurrentItemLibraryGeneration() {
        plugin = MockBukkit.load(FactionsPlugin.class);

        ItemStack original = new ItemBuilder(ItemIcons.NEXT_PAGE.getPath()).build();
        ItemStack detached = new ItemBuilder(ItemIcons.NEXT_PAGE.getPath()).build();
        original.setAmount(32);

        assertEquals(Material.PAPER, original.getType());
        assertEquals(1, detached.getAmount());

        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.title", "&dBridge Reload");
        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.material", "STONE");
        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.data", 0);
        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.url", "");
        AtlasConfig.getInstance().reload();

        ItemStack reloaded = new ItemBuilder(ItemIcons.NEXT_PAGE.getPath()).build();
        assertEquals(Material.PAPER, detached.getType());
        assertEquals(Material.STONE, reloaded.getType());
        assertTrue(reloaded.getItemMeta().getDisplayName().contains("Bridge Reload"));

        YamlConfiguration owner = new YamlConfiguration();
        owner.set("item.material", "DIAMOND");
        owner.set("item.data", 0);
        owner.set("item.title", "&aTransient Item");

        ItemStack transientItem = new ItemBuilder(owner.getConfigurationSection("item")).build();
        assertEquals(Material.DIAMOND, transientItem.getType());
        assertTrue(transientItem.getItemMeta().getDisplayName().contains("Transient Item"));

        ItemBuilder.clearConfigCache();
        assertEquals(Material.STONE,
                new ItemBuilder(ItemIcons.NEXT_PAGE.getPath()).build().getType());
    }

    @Test
    void configuredWorldGuardProtectionRefusesToRunWithoutWorldGuard() {
        plugin = MockBukkit.load(FactionsPlugin.class);
        Conf.worldGuardChecking = true;

        try {
            assertThrows(IntegrationException.class, () -> RegionHook.integrate(plugin));
            assertEquals(IntegrationState.ABSENT, RegionHook.getStatus().getState());
        } finally {
            Conf.worldGuardChecking = false;
            RegionHook.reset();
        }
    }

    @Test
    void factionPlaceholderResolverReturnsStableValuesAndRejectsMalformedIndexes() {
        plugin = MockBukkit.load(FactionsPlugin.class);
        Player player = server.addPlayer();
        ClipPlaceholderAPIManager resolver = new ClipPlaceholderAPIManager();

        assertEquals("No", resolver.onRequest(player, "player_in_faction"));
        assertEquals("0", resolver.onRequest(player, "faction_value_total"));
        assertEquals("N/A", resolver.onRequest(player, "faction_position_unknown"));
        assertEquals("N/A", resolver.onRequest(player, "faction_position_0"));
        assertNull(resolver.onRequest(player, "unknown_placeholder"));
    }

    @Test
    void healthCommandRequiresAdministratorPermission() {
        plugin = MockBukkit.load(FactionsPlugin.class);
        PlayerMock player = server.addPlayer("HealthViewer");

        assertFalse(player.hasPermission("factions.health"));
        assertTrue(server.dispatchCommand(player, "f health"));
        assertFalse(drainMessages(player).stream()
                .anyMatch(message -> message.contains("AtlasFactions Health")));

        player.setOp(true);
        assertTrue(server.dispatchCommand(player, "f health"));
        assertTrue(drainMessages(player).stream()
                .anyMatch(message -> message.contains("AtlasFactions Health")));
    }

    private List<String> drainMessages(MessageTarget sender) {
        List<String> messages = new ArrayList<>();
        String message;

        while ((message = sender.nextMessage()) != null) {
            messages.add(message);
        }

        return messages;
    }
}
