package com.massivecraft.factions.platform.paper.v1_17;

import com.massivecraft.factions.compatibility.MinecraftVersion;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.platform.paper.PaperServerLineage;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.CompletableFuture;

public final class Paper17PlatformProvider implements PlatformProvider {

    @Override
    public String getId() {
        return "paper-async-chunks-v1_17";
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
                && PaperServerLineage.supports(environment);
    }

    @Override
    public void configure(JavaPlugin plugin, ServerEnvironment environment,
                          PlatformRuntime.Builder builder) {
        builder.useChunkLoader(
                this,
                "direct Paper 1.17+ asynchronous chunk loading",
                new PlatformRuntime.ChunkLoader() {
                    @Override
                    public CompletableFuture<PlatformRuntime.ChunkLease> acquire(World world,
                                                                                 int chunkX,
                                                                                 int chunkZ,
                                                                                 boolean generate) {
                        return world.getChunkAtAsync(chunkX, chunkZ, generate).thenApply(chunk -> {
                            if (chunk == null) return null;

                            boolean alreadyTicketed = chunk.getPluginChunkTickets().contains(plugin);
                            if (!alreadyTicketed && !chunk.addPluginChunkTicket(plugin)) {
                                throw new IllegalStateException(
                                        "Unable to retain Paper chunk " + chunkX + ", " + chunkZ
                                );
                            }

                            return new PlatformRuntime.ChunkLease(chunk, () -> {
                                if (!alreadyTicketed) chunk.removePluginChunkTicket(plugin);
                            });
                        });
                    }
                }
        );
    }
}
