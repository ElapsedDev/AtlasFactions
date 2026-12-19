package com.massivecraft.factions.compatibility;

import com.cryptomorin.xseries.XMaterial;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.util.MaterialResolver;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperVersionStartupTest {

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void paperCalendarVersionLoadsConfigurationAndResolvesLegacyMaterials() {
        MockBukkit.mock(new ServerMock() {
            @Override
            public String getVersion() {
                return "26.4.1-74-9f4248b (MC: 26.4.1)";
            }

            @Override
            public String getBukkitVersion() {
                return "26.4.1.build.74-alpha";
            }
        });

        FactionsPlugin plugin = MockBukkit.load(FactionsPlugin.class);
        assertTrue(plugin.isEnabled());
        assertEquals(26, XMaterial.getVersionMajor());
        assertEquals(4, XMaterial.getVersionMinor());
        assertEquals(new MinecraftVersion(26, 4, 1), Compatibility.get().getEnvironment().getMinecraftVersion());
        assertEquals(Material.SPAWNER, MaterialResolver.resolve("MOB_SPAWNER", 0));
        assertEquals(Material.LIME_STAINED_GLASS_PANE, MaterialResolver.resolve("STAINED_GLASS_PANE", 5));
    }
}
