package com.massivecraft.factions.platform.paper.v1_17;

import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.platform.bukkit.BukkitPlatformProvider;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Paper17PlatformProviderTest {

    @Test
    void acceptsPaperAndDeclaredPaperDescendants() {
        Paper17PlatformProvider provider = new Paper17PlatformProvider();

        assertTrue(provider.supports(environment("Paper", "git-Paper-1", "1.17.1")));
        assertTrue(provider.supports(environment("Purpur", "git-Purpur (MC: 1.21.4)", "1.21.4")));
        assertTrue(provider.supports(environment("Leaf", "git-Leaf-50", "1.20.4")));
        assertTrue(provider.supports(environment("Custom", "custom-git-Paper-50", "1.20.4")));
    }

    @Test
    void rejectsSpigotFoliaAndLegacyVersions() {
        Paper17PlatformProvider provider = new Paper17PlatformProvider();

        assertFalse(provider.supports(environment("Spigot", "git-Spigot", "1.21.4")));
        assertFalse(provider.supports(environment("Folia", "git-Folia", "1.21.4")));
        assertFalse(provider.supports(environment("Paper", "git-Paper", "1.16.5")));
    }

    @Test
    void headProfilesSupportPaperAndFoliaWithoutReflection() {
        PaperHeadPlatformProvider provider = new PaperHeadPlatformProvider();

        assertTrue(provider.supports(environment("Paper", "git-Paper", "1.17.1")));
        assertTrue(provider.supports(environment("Folia", "git-Folia", "1.21.4")));
        assertFalse(provider.supports(environment("Spigot", "git-Spigot", "1.21.4")));
        assertFalse(provider.supports(environment("Paper", "git-Paper", "1.16.5")));

        PlatformRuntime.Builder builder = new PlatformRuntime.Builder();
        provider.configure(null, environment("Paper", "git-Paper", "1.17.1"), builder);
        assertTrue(builder.hasContribution("paper-player-heads-v1_17"));
        builder.close();
    }

    @Test
    void isAddedOnTopOfTheBukkitBaseline() {
        ServerEnvironment environment = environment("Paper", "git-Paper", "1.17.1");
        List<PlatformProvider> providers = Platform.select(
                environment,
                Arrays.asList(new BukkitPlatformProvider(), new Paper17PlatformProvider())
        );

        assertEquals(2, providers.size());
        assertEquals("bukkit", providers.get(0).getId());
        assertEquals("paper-async-chunks-v1_17", providers.get(1).getId());

        PlatformRuntime.Builder builder = new PlatformRuntime.Builder();
        providers.get(1).configure(null, environment, builder);
        assertTrue(builder.hasContribution("paper-async-chunks-v1_17"));
        builder.close();
    }

    @Test
    void foliaProviderCanBeDiscoveredWithoutFoliaApiClasses() {
        Set<String> providerIds = new HashSet<>();

        for (PlatformProvider provider : ServiceLoader.load(PlatformProvider.class)) {
            providerIds.add(provider.getId());
        }

        assertTrue(providerIds.contains("folia-v1_19_4"));
        assertTrue(providerIds.contains("paper-async-chunks-v1_17"));
        assertTrue(providerIds.contains("paper-player-heads-v1_17"));
        assertTrue(providerIds.contains("bukkit"));
    }

    private ServerEnvironment environment(String name, String serverVersion, String minecraftVersion) {
        return new ServerEnvironment(
                name,
                serverVersion,
                minecraftVersion + "-R0.1-SNAPSHOT",
                "org.bukkit.craftbukkit",
                17
        );
    }
}
