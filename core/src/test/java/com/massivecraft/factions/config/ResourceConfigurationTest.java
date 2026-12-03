package com.massivecraft.factions.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceConfigurationTest {

    @Test
    void pluginDescriptorDeclaresStableEntrypointAndCommand() throws Exception {
        YamlConfiguration plugin = load("plugin.yml");

        assertEquals("Factions", plugin.getString("name"));
        assertEquals("com.massivecraft.factions.FactionsPlugin", plugin.getString("main"));
        assertEquals(System.getProperty("atlas.project.version"), plugin.getString("version"));
        assertTrue(plugin.getStringList("commands.factions.aliases").contains("f"));
        assertTrue(plugin.getStringList("softdepend").contains("CombatTagPlus"));
        assertTrue(plugin.getStringList("softdepend").contains("PlaceholderAPI"));
        assertFalse(plugin.getStringList("softdepend").contains("MVdWPlaceholderAPI"));
        assertTrue(plugin.getStringList("softdepend").contains("Essentials"));
        assertFalse(plugin.getStringList("softdepend").contains("GalacticEssentials"));
        assertTrue(plugin.getStringList("softdepend").contains("FactionsKore"));
        assertTrue(plugin.getStringList("softdepend").contains("AdvancedSpawners"));
        assertTrue(plugin.getStringList("softdepend").contains("MobStacker"));
        assertTrue(plugin.getStringList("softdepend").contains("CoreProtect"));
        assertTrue(plugin.getStringList("softdepend").contains("PrinterMode"));
        assertFalse(plugin.getStringList("softdepend").contains("LibsDisguises"));
        assertFalse(plugin.getStringList("softdepend").contains("SavageGenBuckets"));
        assertFalse(plugin.getStringList("softdepend").contains("Genbucket"));
        assertFalse(plugin.getStringList("softdepend").contains("SupremeHoes"));
        assertFalse(plugin.getStringList("softdepend").contains("DIMM"));
        assertFalse(plugin.getStringList("softdepend").contains("MobExtras"));
        assertFalse(plugin.getStringList("softdepend").contains("GalacticStacker"));
        assertFalse(plugin.getStringList("softdepend").contains("SilkSpawners"));
        assertFalse(plugin.getStringList("loadbefore").contains("ArkJs"));
    }

    @Test
    void pluginDescriptorRetainsRequiredPermissionHierarchy() throws Exception {
        YamlConfiguration plugin = load("plugin.yml");

        assertTrue(plugin.getBoolean("permissions.factions.kit.admin.children.factions.kit.mod"));
        assertTrue(plugin.getBoolean("permissions.factions.kit.mod.children.factions.kit.halfmod"));
        assertTrue(plugin.getBoolean("permissions.factions.kit.halfmod.children.factions.kit.fullplayer"));
        assertTrue(plugin.getBoolean("permissions.factions.kit.fullplayer.default"));
        assertTrue(plugin.getBoolean("permissions.factions.kit.fullplayer.children.factions.create"));
        assertTrue(plugin.getBoolean("permissions.factions.kit.admin.children.factions.health"));
        assertFalse(plugin.getBoolean("permissions.factions.kit.fullplayer.children.factions.health"));
        assertEquals("op", plugin.getString("permissions.factions.health.default"));
    }

    @Test
    void defaultConfigurationsUseTheCategoryLayoutAndContainCriticalControls() throws Exception {
        YamlConfiguration config = load("config.yml");
        YamlConfiguration factions = load("factions.yml");
        YamlConfiguration menus = load("menus.yml");

        assertEquals("AtlasFactions", config.getString("plugin-name"));
        assertFalse(config.contains("license-key"));
        assertEquals("json", config.getString("storage.backend"));
        assertFalse(config.isConfigurationSection("faction-settings"));
        assertFalse(config.isConfigurationSection("buttons"));

        assertEquals("enemy", factions.getString("faction-settings.default-relation"));
        assertTrue(factions.getBoolean("faction-settings.allow-overclaim"));
        assertTrue(factions.isConfigurationSection("commands"));
        assertTrue(factions.isBoolean("commands.fly"));
        assertTrue(factions.isBoolean("commands.warp"));
        assertTrue(factions.isBoolean("commands.faction-shields"));
        assertFalse(factions.getBoolean("commands.disguises"));

        assertTrue(menus.isConfigurationSection("buttons"));
        assertTrue(menus.isConfigurationSection("mission-settings"));
        assertTrue(menus.isConfigurationSection("upgrade-settings"));
        assertFalse(menus.isConfigurationSection("faction-settings"));
    }

    private YamlConfiguration load(String resourceName) throws IOException {
        InputStream input = ResourceConfigurationTest.class.getClassLoader().getResourceAsStream(resourceName);
        assertNotNull(input, "Missing test resource: " + resourceName);

        try (InputStream resource = input;
             InputStreamReader reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }
}
