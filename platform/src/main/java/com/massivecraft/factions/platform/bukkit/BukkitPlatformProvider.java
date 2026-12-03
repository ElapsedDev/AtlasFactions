package com.massivecraft.factions.platform.bukkit;

import com.massivecraft.factions.compatibility.Compatibility;
import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.CompletableFuture;

public final class BukkitPlatformProvider implements PlatformProvider {

    @Override
    public String getId() {
        return "bukkit";
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    public boolean supports(ServerEnvironment environment) {
        return environment != null && !environment.hasServerMarker("folia");
    }

    @Override
    public void configure(JavaPlugin plugin, ServerEnvironment environment,
                          PlatformRuntime.Builder builder) {
        TaskScheduler scheduler = new BukkitTaskScheduler(plugin);

        builder.useScheduler(
                this,
                "managed Bukkit main-thread scheduler",
                scheduler
        );
        builder.useChunkLoader(
                this,
                "synchronous Bukkit chunk loading",
                new BukkitChunkLoader(scheduler)
        );

        CompatibilityAdapter compatibility = Compatibility.get();
        if (compatibility.supportsPlayerHeadTextures()) {
            builder.useHeadTextures(
                    this,
                    "direct legacy NMS player-head textures",
                    new PlatformRuntime.HeadTextures() {
                        @Override
                        public String read(Player player) {
                            return compatibility.getPlayerTexture(player);
                        }

                        @Override
                        public boolean apply(ItemStack itemStack, String texture) {
                            return compatibility.applyPlayerHeadTexture(itemStack, texture);
                        }
                    }
            );
        }
    }

    static final class BukkitChunkLoader implements PlatformRuntime.ChunkLoader {

        private final TaskScheduler scheduler;

        BukkitChunkLoader(TaskScheduler scheduler) {
            this.scheduler = scheduler;
        }

        @Override
        public CompletableFuture<PlatformRuntime.ChunkLease> acquire(World world, int chunkX,
                                                                      int chunkZ,
                                                                      boolean generate) {
            boolean alreadyLoaded = world.isChunkLoaded(chunkX, chunkZ);

            if (!alreadyLoaded && !world.loadChunk(chunkX, chunkZ, generate)) {
                return CompletableFuture.completedFuture(null);
            }

            Chunk chunk = world.getChunkAt(chunkX, chunkZ);
            Location location = new Location(world, chunkX << 4, 0.0, chunkZ << 4);

            return CompletableFuture.completedFuture(new PlatformRuntime.ChunkLease(
                    chunk,
                    () -> release(chunk, location, alreadyLoaded)
            ));
        }

        private void release(Chunk chunk, Location location, boolean alreadyLoaded) {
            if (alreadyLoaded || !chunk.isLoaded()) return;

            if (scheduler.isOwnedByCurrentThread(location)) {
                chunk.unload(false);
                return;
            }

            try {
                scheduler.runAtLocation("bukkit-chunk-release", location, () -> {
                    if (chunk.isLoaded()) chunk.unload(false);
                });
            } catch (IllegalStateException ignored) {
                // The server will release the chunk naturally after plugin shutdown.
            }
        }
    }
}
