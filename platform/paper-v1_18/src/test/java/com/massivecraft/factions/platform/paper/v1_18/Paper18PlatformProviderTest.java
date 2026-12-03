package com.massivecraft.factions.platform.paper.v1_18;

import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.platform.bukkit.BukkitPlatformProvider;
import com.massivecraft.factions.platform.paper.v1_17.Paper17PlatformProvider;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Paper18PlatformProviderTest {

    private final Paper18PlatformProvider provider = new Paper18PlatformProvider();

    @Test
    void selectsOnlyPaperFamilyServersAtOrAboveOneEighteen() {
        assertTrue(provider.supports(environment("Paper", "1.18.2")));
        assertTrue(provider.supports(environment("Pufferfish", "1.21.4")));
        assertTrue(provider.supports(environment("Leaf", "1.21.4")));
        assertFalse(provider.supports(environment("Paper", "1.17.1")));
        assertFalse(provider.supports(environment("Spigot", "1.21.4")));
        assertFalse(provider.supports(environment("Folia", "1.21.4")));
    }

    @Test
    void paperCapabilitiesAreSelectedAdditively() {
        ServerEnvironment environment = environment("Paper", "1.18.2");
        List<PlatformProvider> providers = Platform.select(
                environment,
                Arrays.asList(
                        new Paper18PlatformProvider(),
                        new BukkitPlatformProvider(),
                        new Paper17PlatformProvider()
                )
        );

        assertEquals(3, providers.size());
        assertEquals("bukkit", providers.get(0).getId());
        assertEquals("paper-async-chunks-v1_17", providers.get(1).getId());
        assertEquals("paper-equipment-v1_18", providers.get(2).getId());

        PlatformRuntime.Builder builder = new PlatformRuntime.Builder();
        provider.configure(null, environment, builder);
        assertTrue(builder.hasContribution("paper-equipment-v1_18"));
        builder.close();
    }

    @Test
    void foliaDoesNotSilentlyReceiveTheBukkitScheduler() {
        assertTrue(Platform.select(
                environment("Folia", "1.21.4"),
                Arrays.asList(
                        new BukkitPlatformProvider(),
                        new Paper17PlatformProvider(),
                        new Paper18PlatformProvider()
                )
        ).isEmpty());
    }

    private ServerEnvironment environment(String name, String version) {
        return new ServerEnvironment(
                name,
                "git-" + name + " (MC: " + version + ")",
                version + "-R0.1-SNAPSHOT",
                "org.bukkit.craftbukkit",
                17
        );
    }
}
