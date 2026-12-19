package com.massivecraft.factions.compatibility.legacy;

import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyCompatibilityProviderTest {

    @Test
    void acceptsOnlyVersionedLegacyServers() {
        LegacyCompatibilityProvider provider = new LegacyCompatibilityProvider();

        assertTrue(provider.supports(environment("1.8.8", "v1_8_R3", 8)));
        assertTrue(provider.supports(environment("1.12.2", "v1_12_R1", 8)));
        assertTrue(provider.supports(environment("1.16.5", "v1_16_R3", 8)));
        assertFalse(provider.supports(environment("1.13.2", "v1_13_R2", 8)));
        assertFalse(provider.supports(environment("1.17.1", "v1_17_R1", 17)));
        assertFalse(provider.supports(environment("1.12.2", "unversioned", 8)));
    }

    @Test
    @SuppressWarnings("deprecation")
    void createsConfiguredItemsWithLegacyDataValues() {
        LegacyCompatibilityAdapter adapter = new LegacyCompatibilityAdapter(
                environment("1.8.8", "v1_8_R3", 8),
                unusedNms()
        );

        ItemStack legacyName = adapter.createItem("STAINED_GLASS_PANE", 1, 5);
        assertEquals(Material.STAINED_GLASS_PANE, legacyName.getType());
        assertEquals(5, legacyName.getData().getData());

        ItemStack modernName = adapter.createItem("LIME_STAINED_GLASS_PANE", 1, 0);
        assertEquals(Material.STAINED_GLASS_PANE, modernName.getType());
        assertEquals(5, modernName.getData().getData());
    }

    @Test
    void onlyMatchingLegacyRevisionContributesEquipment() {
        LegacyEquipmentProvider provider = new LegacyEquipmentProvider();
        assertTrue(provider.supports(environment("1.8.8", "v1_8_R3", 25)));
        assertTrue(provider.requiresOwnerThread());
        assertFalse(provider.supports(environment("1.8.3", "v1_8_R2", 8)));
        assertFalse(provider.supports(environment("1.12.2", "v1_12_R1", 8)));
        assertFalse(provider.supports(environment("1.16.5", "v1_16_R3", 8)));
        assertFalse(provider.supports(environment("1.17.1", "v1_8_R3", 17)));
    }

    @Test
    void reportsActionBarsOnlyWhenTheSelectedAdapterCanSendThem() {
        LegacyCompatibilityAdapter fallback = new LegacyCompatibilityAdapter(
                environment("1.12.2", "v1_12_R1", 8), unusedNms());
        assertFalse(fallback.supportsActionBar());
        assertTrue(fallback.getLimitations().containsKey("ACTION_BAR"));
        assertFalse(fallback.getCapabilities().containsKey("ACTION_BAR"));
    }

    private CompatibilityAdapter.Nms unusedNms() {
        return (CompatibilityAdapter.Nms) Proxy.newProxyInstance(
                CompatibilityAdapter.Nms.class.getClassLoader(),
                new Class<?>[]{CompatibilityAdapter.Nms.class},
                (proxy, method, arguments) -> "supportsActionBar".equals(method.getName()) ? false : null
        );
    }

    private ServerEnvironment environment(String version, String revision, int javaVersion) {
        String craftPackage = "unversioned".equals(revision)
                ? "org.bukkit.craftbukkit"
                : "org.bukkit.craftbukkit." + revision;
        return new ServerEnvironment("Spigot", version, version, craftPackage, javaVersion);
    }
}
