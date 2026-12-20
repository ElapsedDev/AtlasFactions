package com.massivecraft.factions.integration.essentialsx.v2;

import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EssentialsXV2IntegrationTest {

    @Test
    void falseMetadataAfterUnvanishDoesNotHideThePlayer() {
        List<MetadataValue> metadata = new ArrayList<>();
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "hasMetadata": return !metadata.isEmpty();
                        case "getMetadata": return metadata;
                        default: throw new AssertionError(method.getName());
                    }
                });

        metadata.add(vanished(false));
        assertFalse(EssentialsXV2Integration.hasVanishMetadata(player));
        metadata.add(vanished(true));
        assertTrue(EssentialsXV2Integration.hasVanishMetadata(player));
    }

    private MetadataValue vanished(boolean value) {
        return (MetadataValue) Proxy.newProxyInstance(MetadataValue.class.getClassLoader(),
                new Class<?>[]{MetadataValue.class}, (proxy, method, args) -> value);
    }
}
