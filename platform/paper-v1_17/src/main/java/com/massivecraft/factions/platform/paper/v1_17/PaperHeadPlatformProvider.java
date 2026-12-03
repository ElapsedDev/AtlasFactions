package com.massivecraft.factions.platform.paper.v1_17;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.massivecraft.factions.compatibility.MinecraftVersion;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.platform.paper.PaperServerLineage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class PaperHeadPlatformProvider implements PlatformProvider {

    @Override
    public String getId() {
        return "paper-player-heads-v1_17";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(ServerEnvironment environment) {
        MinecraftVersion version = environment.getMinecraftVersion();
        return version != null
                && version.isAtLeast(1, 17, 0)
                && (PaperServerLineage.supports(environment)
                || environment.hasServerMarker("folia"));
    }

    @Override
    public void configure(JavaPlugin plugin, ServerEnvironment environment,
                          PlatformRuntime.Builder builder) {
        builder.useHeadTextures(
                this,
                "direct Paper player-profile textures",
                new PaperHeadTextures()
        );
    }

    private static final class PaperHeadTextures implements PlatformRuntime.HeadTextures {

        @Override
        public String read(Player player) {
            if (player == null) return null;

            for (ProfileProperty property : player.getPlayerProfile().getProperties()) {
                if (!"textures".equals(property.getName())) continue;

                String value = property.getValue();
                if (value != null && !value.isEmpty()) return value;
            }

            return null;
        }

        @Override
        public boolean apply(ItemStack itemStack, String texture) {
            if (itemStack == null || texture == null || texture.isEmpty()) return false;

            ItemMeta itemMeta = itemStack.getItemMeta();
            if (!(itemMeta instanceof SkullMeta)) return false;

            PlayerProfile profile = Bukkit.createProfile(textureId(texture));
            profile.setProperty(new ProfileProperty("textures", texture));

            SkullMeta skullMeta = (SkullMeta) itemMeta;
            skullMeta.setPlayerProfile(profile);
            itemStack.setItemMeta(skullMeta);
            return true;
        }

        private UUID textureId(String texture) {
            return UUID.nameUUIDFromBytes(texture.getBytes(StandardCharsets.UTF_8));
        }
    }
}
