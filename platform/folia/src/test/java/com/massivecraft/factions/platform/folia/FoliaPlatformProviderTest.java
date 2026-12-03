package com.massivecraft.factions.platform.folia;

import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.bukkit.BukkitPlatformProvider;
import com.massivecraft.factions.platform.paper.v1_17.Paper17PlatformProvider;
import com.massivecraft.factions.platform.paper.v1_18.Paper18PlatformProvider;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FoliaPlatformProviderTest {

    @Test
    void acceptsSupportedFoliaRuntime() {
        FoliaPlatformProvider provider = new FoliaPlatformProvider();

        assertTrue(provider.supports(environment("Folia", "git-Folia", "1.19.4", 17)));
        assertTrue(provider.supports(environment("Folia", "git-Folia", "1.21.4", 21)));
    }

    @Test
    void rejectsPaperOldFoliaAndOldJava() {
        FoliaPlatformProvider provider = new FoliaPlatformProvider();

        assertFalse(provider.supports(environment("Paper", "git-Paper", "1.21.4", 21)));
        assertFalse(provider.supports(environment("Folia", "git-Folia", "1.19.3", 17)));
        assertFalse(provider.supports(environment("Folia", "git-Folia", "1.20.1", 16)));
    }

    @Test
    void replacesBukkitAndPaperLayersOnFolia() {
        ServerEnvironment environment = environment("Folia", "git-Folia", "1.20.1", 17);
        List<PlatformProvider> providers = Platform.select(
                environment,
                Arrays.asList(
                        new BukkitPlatformProvider(),
                        new Paper17PlatformProvider(),
                        new Paper18PlatformProvider(),
                        new FoliaPlatformProvider()
                )
        );

        assertEquals(1, providers.size());
        assertEquals("folia-v1_19_4", providers.get(0).getId());
    }

    private ServerEnvironment environment(String name, String serverVersion,
                                          String minecraftVersion, int javaVersion) {
        return new ServerEnvironment(
                name,
                serverVersion,
                minecraftVersion + "-R0.1-SNAPSHOT",
                "org.bukkit.craftbukkit",
                javaVersion
        );
    }
}
