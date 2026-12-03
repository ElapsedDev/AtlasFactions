package com.massivecraft.factions.platform.folia;

import com.massivecraft.factions.compatibility.MinecraftVersion;
import com.massivecraft.factions.compatibility.ServerEnvironment;
import com.massivecraft.factions.platform.PlatformProvider;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.CompletableFuture;

public final class FoliaPlatformProvider implements PlatformProvider {

    @Override
    public String getId() {
        return "folia-v1_19_4";
    }

    @Override
    public int getPriority() {
        return 1000;
    }

    @Override
    public boolean supports(ServerEnvironment environment) {
        if (environment == null || !environment.hasServerMarker("folia")) return false;

        MinecraftVersion version = environment.getMinecraftVersion();
        return version != null
                && version.isAtLeast(1, 19, 4)
                && environment.getJavaVersion() >= 17;
    }

    @Override
    public void configure(JavaPlugin plugin, ServerEnvironment environment,
                          PlatformRuntime.Builder builder) {
        if (plugin == null) throw new NullPointerException("plugin");

        TaskScheduler scheduler = new FoliaTaskScheduler(plugin);
        builder.useScheduler(
                this,
                "direct Folia global, region, and entity scheduler",
                scheduler
        );
        builder.useChunkLoader(
                this,
                "Folia region-owned chunk loading",
                new RegionChunkLoader(plugin, scheduler)
        );
        builder.useEquipmentSender(
                this,
                "direct Folia/Paper equipment change packets",
                new EquipmentPacketSender()
        );
    }

    private static final class RegionChunkLoader implements PlatformRuntime.ChunkLoader {

        private final JavaPlugin plugin;
        private final TaskScheduler scheduler;

        private RegionChunkLoader(JavaPlugin plugin, TaskScheduler scheduler) {
            this.plugin = plugin;
            this.scheduler = scheduler;
        }

        @Override
        public CompletableFuture<PlatformRuntime.ChunkLease> acquire(World world, int chunkX,
                                                                     int chunkZ,
                                                                     boolean generate) {
            if (world == null) throw new NullPointerException("world");

            CompletableFuture<PlatformRuntime.ChunkLease> future = new CompletableFuture<>();
            Location location = new Location(world, chunkX << 4, 0.0, chunkZ << 4);

            try {
                scheduler.runAtLocation(
                        "folia-chunk-load-" + world.getName() + '-' + chunkX + '-' + chunkZ,
                        location,
                        () -> completeChunkLoad(future, world, chunkX, chunkZ, generate)
                );
            } catch (RuntimeException | Error failure) {
                future.completeExceptionally(failure);
            }

            return future;
        }

        private void completeChunkLoad(CompletableFuture<PlatformRuntime.ChunkLease> future,
                                       World world,
                                       int chunkX, int chunkZ, boolean generate) {
            try {
                if (!world.isChunkLoaded(chunkX, chunkZ)
                        && !world.loadChunk(chunkX, chunkZ, generate)) {
                    future.complete(null);
                    return;
                }

                Chunk chunk = world.getChunkAt(chunkX, chunkZ);
                boolean alreadyTicketed = chunk.getPluginChunkTickets().contains(plugin);

                if (!alreadyTicketed && !chunk.addPluginChunkTicket(plugin)) {
                    future.completeExceptionally(new IllegalStateException(
                            "Unable to retain Folia chunk " + chunkX + ", " + chunkZ
                    ));
                    return;
                }

                Location location = new Location(world, chunkX << 4, 0.0, chunkZ << 4);
                future.complete(new PlatformRuntime.ChunkLease(
                        chunk,
                        () -> release(chunk, location, alreadyTicketed)
                ));
            } catch (Throwable failure) {
                future.completeExceptionally(failure);
            }
        }

        private void release(Chunk chunk, Location location, boolean alreadyTicketed) {
            if (alreadyTicketed) return;

            if (scheduler.isOwnedByCurrentThread(location)) {
                chunk.removePluginChunkTicket(plugin);
                return;
            }

            try {
                scheduler.runAtLocation(
                        "folia-chunk-release-" + chunk.getX() + '-' + chunk.getZ(),
                        location,
                        () -> chunk.removePluginChunkTicket(plugin)
                );
            } catch (IllegalStateException ignored) {
                // Folia removes the plugin ticket while disabling the plugin.
            }
        }
    }

    private static final class EquipmentPacketSender implements PlatformRuntime.EquipmentSender {

        @Override
        public void send(Player recipient, Player target, ItemStack itemStack, int armorSlot) {
            recipient.sendEquipmentChange(target, slot(armorSlot), itemStack);
        }

        private EquipmentSlot slot(int armorSlot) {
            switch (armorSlot) {
                case 1:
                    return EquipmentSlot.FEET;
                case 2:
                    return EquipmentSlot.LEGS;
                case 3:
                    return EquipmentSlot.CHEST;
                case 4:
                    return EquipmentSlot.HEAD;
                default:
                    return EquipmentSlot.HAND;
            }
        }
    }
}
