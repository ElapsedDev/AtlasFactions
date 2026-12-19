package com.massivecraft.factions.compatibility.modern;

import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModernCompatibilityProviderTest {

    @Test
    void acceptsModernVersionsAndRejectsLegacyVersions() {
        ModernCompatibilityProvider provider = new ModernCompatibilityProvider();

        assertTrue(provider.supports(environment("1.17.1", 17)));
        assertTrue(provider.supports(environment("1.21.4", 21)));
        assertTrue(provider.supports(environment("Folia", "1.21.4", 21)));
        assertFalse(provider.supports(environment("1.16.5", 8)));
    }

    @Test
    void selectsModernForCalendarVersionsFromTheApiOrServerBanner() {
        ModernCompatibilityProvider provider = new ModernCompatibilityProvider();
        String banner = "26.4.1-74-main@9f4248b";
        assertTrue(provider.supports(new ServerEnvironment(
                "Paper", banner, "26.4.1.build.74-alpha", "org.bukkit.craftbukkit", 25)));
        assertTrue(provider.supports(new ServerEnvironment(
                "Paper", banner, "unknown", "org.bukkit.craftbukkit", 25)));
        assertFalse(provider.supports(environment("unknown", 25)));
    }

    @Test
    void containsOnlyVersionCompatibilityCapabilities() {
        ModernCompatibilityProvider provider = new ModernCompatibilityProvider();
        ServerEnvironment environment = environment("Spigot", "1.21.4", 21);
        CompatibilityAdapter adapter = provider.create("atlasfactions", environment);

        assertEquals("bukkit-modern", adapter.getId());
        assertFalse(adapter.getCapabilities().containsKey("CHUNKS"));
        assertFalse(adapter.getCapabilities().containsKey("SCHEDULER"));
        assertFalse(adapter.getCapabilities().containsKey("EQUIPMENT_PACKETS"));
    }

    @Test
    void convertsCommonLegacyMaterialNames() {
        ModernCompatibilityAdapter adapter = new ModernCompatibilityAdapter(
                "atlasfactions",
                environment("1.21.4", 21)
        );

        assertEquals(Material.OAK_DOOR, adapter.resolveMaterial("WOOD_DOOR", 0));
        assertEquals(Material.GOLDEN_AXE, adapter.resolveMaterial("GOLD_AXE", 0));
        assertEquals(Material.LIME_STAINED_GLASS_PANE,
                adapter.resolveMaterial("STAINED_GLASS_PANE", 5));
        assertEquals(Material.RED_STAINED_GLASS_PANE,
                adapter.resolveMaterial("STAINED_GLASS_PANE", 14));
        assertEquals(Material.LIME_WOOL, adapter.resolveMaterial("WOOL", 5));
        assertEquals(Material.RED_TERRACOTTA, adapter.resolveMaterial("STAINED_CLAY", 14));
        assertEquals(Material.CLOCK, adapter.resolveMaterial("WATCH", 0));
        assertEquals(Material.GOLDEN_SHOVEL, adapter.resolveMaterial("GOLD_SPADE", 0));
        assertEquals(Material.WOODEN_AXE, adapter.resolveMaterial("WOOD_AXE", 0));
        assertTrue(adapter.supportsColoredDust());
    }

    private ServerEnvironment environment(String version, int javaVersion) {
        return environment("Paper", version, javaVersion);
    }

    private ServerEnvironment environment(String name, String version, int javaVersion) {
        return new ServerEnvironment(
                name,
                version,
                version,
                "org.bukkit.craftbukkit",
                javaVersion
        );
    }
}
