package com.massivecraft.factions.config;

import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.config.adapter.ConfigAdapter;
import com.massivecraft.factions.config.adapter.ScalarAdapter;
import com.massivecraft.factions.config.settings.FactionSettings;
import com.massivecraft.factions.config.settings.FactionTopSettings;
import com.massivecraft.factions.config.settings.FlySettings;
import com.massivecraft.factions.config.settings.MenuEntry;
import com.massivecraft.factions.config.settings.MenuSettings;
import com.massivecraft.factions.config.settings.PluginSettings;
import com.massivecraft.factions.config.settings.RaidSettings;
import com.massivecraft.factions.config.settings.UpgradeSettings;
import com.massivecraft.factions.elapsed.objects.FlyParticle;
import com.massivecraft.factions.item.ItemIcons;
import com.massivecraft.factions.item.ItemLibrary;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.structure.FactionPhase;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtlasConfigMockTest {

    private ServerMock server;
    private FactionsPlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(FactionsPlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void emptyShopCommandListIsQuietButMalformedOffersStillWarn() {
        String path = "shop-settings.items.3";
        AtlasConfig config = AtlasConfig.getInstance();
        List<String> messages = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record.getMessage().contains(path)) messages.add(record.getMessage());
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };
        plugin.getLogger().addHandler(handler);
        try {
            config.reload();
            assertTrue(messages.isEmpty());
            assertEquals(2, config.getMenu().getShopItems().size());

            ConfigurationTestFiles.set(plugin, "menus.yml", path + ".commands", "not a list");
            config.reload();
            assertFalse(messages.isEmpty());
            assertEquals(2, config.getMenu().getShopItems().size());

            messages.clear();
            ConfigurationTestFiles.set(plugin, "menus.yml", path + ".commands", Collections.singletonList("give <player> bread 1"));
            config.reload();
            assertTrue(messages.isEmpty());
            assertEquals(3, config.getMenu().getShopItems().size());
        } finally {
            plugin.getLogger().removeHandler(handler);
        }
    }

    @Test
    void publishedCollectionsAndConfiguredItemsCannotMutateTheirGeneration() {
        FactionSettings faction = AtlasConfig.getInstance().getFaction();
        FlySettings fly = AtlasConfig.getInstance().getFly();
        RaidSettings raid = AtlasConfig.getInstance().getRaid();
        FactionTopSettings factionTop = AtlasConfig.getInstance().getFactionTop();
        UpgradeSettings upgrade = AtlasConfig.getInstance().getUpgrade();
        MenuSettings menu = AtlasConfig.getInstance().getMenu();

        assertThrows(UnsupportedOperationException.class, () -> faction.getValidEntityTypes().clear());
        assertThrows(UnsupportedOperationException.class, () -> fly.getParticles().clear());
        assertThrows(UnsupportedOperationException.class, () -> raid.getEndMessages().add("changed"));
        assertThrows(UnsupportedOperationException.class, () -> raid.getPhases().clear());
        assertThrows(UnsupportedOperationException.class, () -> factionTop.getSpawnerValues().clear());
        assertThrows(UnsupportedOperationException.class, () -> factionTop.getBlockValues().clear());
        assertThrows(UnsupportedOperationException.class, () -> factionTop.getItemValues().clear());
        assertThrows(UnsupportedOperationException.class, () -> upgrade.getUpgrades().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getWarpSlots().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getCornerPanels().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getPlayerSettings().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getShopItems().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getMissions().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getPermissionSlots().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getAuditLogSlots().clear());
        assertThrows(UnsupportedOperationException.class, () -> menu.getUpgradeItems().clear());
        assertFalse(menu.getCornerPanels().isEmpty());
        assertThrows(
                UnsupportedOperationException.class,
                () -> menu.getCornerPanels().get(0).getCorners().clear()
        );

        assertFalse(raid.getPhases().isEmpty());
        FactionPhase phase = raid.getPhases().get(raid.getDefaultPhase());
        assertThrows(UnsupportedOperationException.class, () -> phase.getRestrictions().clear());

        assertFalse(upgrade.getUpgrades().isEmpty());
        assertThrows(
                UnsupportedOperationException.class,
                () -> upgrade.getUpgrades().values().iterator().next().clear()
        );

        assertFalse(faction.getWarpIcons().isEmpty());
        ItemStack icon = faction.getWarpIcons().iterator().next();
        int iconAmount = icon.getAmount();
        icon.setAmount(iconAmount + 1);
        assertEquals(iconAmount, faction.getWarpIcons().iterator().next().getAmount());

        assertFalse(fly.getParticles().isEmpty());
        FlyParticle particle = fly.getParticles().iterator().next();
        ItemStack particleItem = particle.getItem();
        int particleAmount = particleItem.getAmount();
        particleItem.setAmount(particleAmount + 1);
        assertEquals(particleAmount, particle.getItem().getAmount());
    }

    @Test
    void categoryFilesReloadAndFeedTheLegacyInMemoryView() {
        File factionsFile = new File(plugin.getDataFolder(), "factions.yml");
        File menusFile = new File(plugin.getDataFolder(), "menus.yml");

        assertTrue(factionsFile.isFile());
        assertTrue(menusFile.isFile());
        assertTrue(new File(plugin.getDataFolder(), "messages.yml").isFile());

        FileConfiguration factions = YamlConfiguration.loadConfiguration(factionsFile);
        FileConfiguration menus = YamlConfiguration.loadConfiguration(menusFile);
        assertTrue(factions.isConfigurationSection("faction-settings"));
        assertFalse(factions.getStringList("show").isEmpty());
        assertFalse(factions.isConfigurationSection("buttons"));
        assertTrue(menus.isConfigurationSection("buttons"));
        assertTrue(menus.isConfigurationSection("mission-settings"));
        assertFalse(menus.isConfigurationSection("faction-settings"));

        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.hcf-enabled", true);
        ConfigurationTestFiles.set(plugin, "menus.yml", "fly-settings.enabled", false);
        ConfigurationTestFiles.set(plugin, "menus.yml", "vault-settings.main.title", "Reloaded Vaults");
        AtlasConfig.getInstance().reload();

        assertTrue(AtlasConfig.getInstance().getFaction().isHcfEnabled());
        assertFalse(AtlasConfig.getInstance().getFly().isEnabled());
        assertEquals("Reloaded Vaults", AtlasConfig.getInstance().getMenu().getVaultManagerTitle());
        assertTrue(plugin.getConfig().getBoolean("faction-settings.hcf-enabled"));
        assertFalse(plugin.getConfig().getBoolean("fly-settings.enabled"));

        ConfigurationTestFiles.set(plugin, "factions.yml", "faction-settings.hcf-enabled", null);
        AtlasConfig.getInstance().reload();

        factions = YamlConfiguration.loadConfiguration(factionsFile);
        assertTrue(factions.isSet("faction-settings.hcf-enabled"));
        assertFalse(factions.getBoolean("faction-settings.hcf-enabled"));

        AtlasConfig.getInstance().setGrace(true);
        factions = YamlConfiguration.loadConfiguration(factionsFile);
        assertTrue(factions.getBoolean("faction-settings.toggles.grace"));
        assertTrue(AtlasConfig.getInstance().getFaction().isGrace());
        assertTrue(plugin.getConfig().getBoolean("faction-settings.toggles.grace"));
    }

    @Test
    void dynamicMenuEntriesAndParticleItemsFollowReloads() {
        MenuSettings original = AtlasConfig.getInstance().getMenu();
        FlyParticle particle = AtlasConfig.getInstance().getFly().getParticles().iterator().next();
        String customPath = "shop-settings.items.c9-verification";

        assertEquals(500, original.getShopItems().get(0).getCost());

        ConfigurationTestFiles.set(plugin, "menus.yml", "shop-settings.items.1.cost", 725);
        ConfigurationTestFiles.set(plugin, "menus.yml", "fly-settings.particle-menu.particles.1.title", "&dReloaded Particle");
        ConfigurationTestFiles.set(plugin, "menus.yml", customPath + ".material", "STONE");
        ConfigurationTestFiles.set(plugin, "menus.yml", customPath + ".data", 0);
        ConfigurationTestFiles.set(plugin, "menus.yml", customPath + ".title", "&aCustom Shop Item");
        ConfigurationTestFiles.set(
                plugin,
                "menus.yml",
                customPath + ".lore",
                Collections.singletonList("&7Dynamic entry")
        );
        ConfigurationTestFiles.set(plugin, "menus.yml", customPath + ".slot", 8);
        ConfigurationTestFiles.set(plugin, "menus.yml", customPath + ".cost", 925);
        ConfigurationTestFiles.set(plugin, "menus.yml", customPath + ".commands", Collections.singletonList("say custom"));
        AtlasConfig.getInstance().reload();

        MenuSettings reloaded = AtlasConfig.getInstance().getMenu();
        MenuEntry.Shop custom = reloaded.getShopItems().stream()
                .filter(entry -> entry.getId().equals("c9-verification"))
                .findFirst()
                .orElse(null);

        assertEquals(500, original.getShopItems().get(0).getCost());
        assertEquals(725, reloaded.getShopItems().get(0).getCost());
        assertTrue(particle.getItem().getItemMeta().getDisplayName().contains("Reloaded Particle"));
        assertTrue(ItemLibrary.getInstance().contains(reloaded.getShopItems().get(0)));
        assertNotNull(custom);
        assertEquals(925, custom.getCost());
        assertEquals("say custom", custom.getCommands().get(0));

        ItemStack item = ItemLibrary.getInstance().create(custom);
        assertEquals(Material.STONE, item.getType());
        assertTrue(item.getItemMeta().getDisplayName().contains("Custom Shop Item"));
    }

    @Test
    void malformedItemReloadKeepsThePreviousDefinition() {
        ItemStack original = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);
        CompatibilityAdapter installed = Compatibility.get();

        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.material", "C9_REJECTED");
        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.url", "");
        ConfigurationTestFiles.set(plugin, "menus.yml", "buttons.next-button.title", "&cMust Not Publish");

        Compatibility.install((CompatibilityAdapter) Proxy.newProxyInstance(
                CompatibilityAdapter.class.getClassLoader(),
                new Class<?>[]{CompatibilityAdapter.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("createItem")
                            && arguments != null
                            && "C9_REJECTED".equals(arguments[0])) {
                        throw new IllegalArgumentException("Rejected test material");
                    }

                    return method.invoke(installed, arguments);
                }
        ));

        try {
            AtlasConfig.getInstance().reload();
        } finally {
            Compatibility.install(installed);
        }

        ItemStack preserved = ItemLibrary.getInstance().create(ItemIcons.NEXT_PAGE);
        assertEquals(original.getType(), preserved.getType());
        assertEquals(
                original.getItemMeta().getDisplayName(),
                preserved.getItemMeta().getDisplayName()
        );
    }

    @Test
    void firstCategoryCreationImportsTheLegacyServerValue() {
        File factionsFile = new File(plugin.getDataFolder(), "factions.yml");
        assertTrue(factionsFile.delete());

        plugin.getConfig().set("faction-settings.hcf-enabled", true);
        plugin.saveConfig();
        AtlasConfig.getInstance().reload();

        FileConfiguration factions = YamlConfiguration.loadConfiguration(factionsFile);
        assertTrue(factions.getBoolean("faction-settings.hcf-enabled"));
        assertTrue(AtlasConfig.getInstance().getFaction().isHcfEnabled());
    }

    @Test
    void legacyLanguageFileMovesToTheCurrentMessageFile() {
        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        assertTrue(messagesFile.delete());

        TL message = TL.COMMAND_RELOAD_DESCRIPTION;
        String original = message.getDefault();
        ConfigurationTestFiles.set(plugin, "lang.yml", message.getPath(), "Legacy reload message");

        try {
            plugin.initializeMessages();

            assertTrue(messagesFile.isFile());
            assertEquals("Legacy reload message", message.getDefault());
        } finally {
            message.setDefault(original);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void failedReloadKeepsPreviousSettingsAndReportsItsPath() throws Exception {
        AtlasConfig config = AtlasConfig.getInstance();
        PluginSettings pluginSettings = config.getPlugin();
        FactionSettings factionSettings = config.getFaction();
        FlySettings flySettings = config.getFly();
        RaidSettings raidSettings = config.getRaid();
        FactionTopSettings factionTopSettings = config.getFactionTop();
        UpgradeSettings upgradeSettings = config.getUpgrade();
        MenuSettings menuSettings = config.getMenu();
        List<LogRecord> records = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        };

        Field adaptersField = AtlasConfig.class.getDeclaredField("adapters");
        adaptersField.setAccessible(true);
        Map<Class<? extends ConfigAdapter>, ConfigAdapter> adapters =
                (Map<Class<? extends ConfigAdapter>, ConfigAdapter>) adaptersField.get(config);
        ConfigAdapter previous = adapters.put(ScalarAdapter.class, new FailingAdapter());
        plugin.getLogger().addHandler(handler);

        try {
            config.reload();
        } finally {
            plugin.getLogger().removeHandler(handler);
            adapters.put(ScalarAdapter.class, previous);
        }

        assertSame(pluginSettings, config.getPlugin());
        assertSame(factionSettings, config.getFaction());
        assertSame(flySettings, config.getFly());
        assertSame(raidSettings, config.getRaid());
        assertSame(factionTopSettings, config.getFactionTop());
        assertSame(upgradeSettings, config.getUpgrade());
        assertSame(menuSettings, config.getMenu());
        assertTrue(records.stream().anyMatch(record ->
                record.getMessage().contains("config.yml")
                        && record.getMessage().contains("plugin-name")
                        && record.getMessage().contains("previous in-memory settings")
        ));
    }

    private static final class FailingAdapter implements ConfigAdapter {

        @Override
        public Object read(
                FactionsPlugin plugin,
                FileConfiguration config,
                Field field,
                String path,
                Object defaultValue
        ) {
            throw new IllegalArgumentException("Test failure");
        }
    }
}
