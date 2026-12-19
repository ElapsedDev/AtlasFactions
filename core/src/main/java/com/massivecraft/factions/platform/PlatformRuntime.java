package com.massivecraft.factions.platform;

import com.massivecraft.factions.spi.TaskScheduler;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

public final class PlatformRuntime implements AutoCloseable {

    private final TaskScheduler taskScheduler;
    private final ChunkLoader chunkLoader;
    private final EquipmentSender equipmentSender;
    private final HeadTextures headTextures;
    private final List<String> layers;
    private final Map<String, String> capabilities;
    private final Map<String, String> limitations;
    private final AtomicBoolean closed;

    private PlatformRuntime(Builder builder) {
        if (builder.scheduler == null) {
            throw new IllegalStateException("No platform scheduler supports this server.");
        }
        if (builder.chunkLoader == null) {
            throw new IllegalStateException("No platform chunk loader supports this server.");
        }

        this.taskScheduler = builder.scheduler.value;
        this.chunkLoader = builder.chunkLoader.value;
        this.equipmentSender = builder.equipmentSender == null
                ? null
                : builder.equipmentSender.value;
        this.headTextures = builder.headTextures == null
                ? null
                : builder.headTextures.value;
        this.layers = Collections.unmodifiableList(new ArrayList<>(builder.layers));

        Map<String, String> available = new LinkedHashMap<>();
        available.put("LAYERS", String.join(" + ", layers));
        available.put("SCHEDULER", builder.scheduler.report());
        available.put("CHUNKS", builder.chunkLoader.report());
        if (builder.equipmentSender != null) {
            available.put("EQUIPMENT_PACKETS", builder.equipmentSender.report());
        }
        if (builder.headTextures != null) {
            available.put("PLAYER_HEADS", builder.headTextures.report());
        }
        this.capabilities = Collections.unmodifiableMap(available);

        Map<String, String> unavailable = new LinkedHashMap<>();
        if (builder.equipmentSender == null) {
            unavailable.put(
                    "EQUIPMENT_PACKETS",
                    "no active platform layer provides direct equipment updates"
            );
        }
        if (builder.headTextures == null) {
            unavailable.put(
                    "PLAYER_HEADS",
                    "no active platform layer provides direct player-head textures"
            );
        }
        this.limitations = Collections.unmodifiableMap(unavailable);
        this.closed = new AtomicBoolean();
    }

    public TaskScheduler getTaskScheduler() {
        return taskScheduler;
    }

    public List<String> getLayers() {
        return layers;
    }

    public Map<String, String> getCapabilities() {
        return capabilities;
    }

    public Map<String, String> getLimitations() {
        return limitations;
    }

    public boolean supportsEquipmentPackets() {
        return equipmentSender != null;
    }

    public boolean supportsPlayerHeadTextures() {
        return headTextures != null;
    }

    public String getPlayerTexture(Player player) {
        return headTextures == null ? null : headTextures.read(player);
    }

    public boolean applyPlayerHeadTexture(ItemStack itemStack, String texture) {
        return headTextures != null && headTextures.apply(itemStack, texture);
    }

    public CompletableFuture<ChunkLease> acquireChunk(World world, int chunkX, int chunkZ,
                                                       boolean generate) {
        return chunkLoader.acquire(world, chunkX, chunkZ, generate);
    }

    public void sendArmorUpdate(Player recipient, Player target, ItemStack itemStack,
                                int armorSlot) {
        if (equipmentSender == null) {
            throw new UnsupportedOperationException("Equipment packet updates are unavailable");
        }
        if (equipmentSender.requiresOwnerThread() && !taskScheduler.isOwnedByCurrentThread(recipient)) {
            throw new IllegalStateException("Equipment updates must run on the recipient's owner thread");
        }

        equipmentSender.send(recipient, target, itemStack, armorSlot);
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) return;
        taskScheduler.close();
    }

    public interface ChunkLoader {

        CompletableFuture<ChunkLease> acquire(World world, int chunkX, int chunkZ,
                                              boolean generate);
    }

    public static final class ChunkLease implements AutoCloseable {

        private final Chunk chunk;
        private final Runnable release;
        private final AtomicBoolean released;

        public ChunkLease(Chunk chunk, Runnable release) {
            this.chunk = Objects.requireNonNull(chunk, "chunk");
            this.release = Objects.requireNonNull(release, "release");
            this.released = new AtomicBoolean();
        }

        public Chunk getChunk() {
            return chunk;
        }

        @Override
        public void close() {
            if (!released.compareAndSet(false, true)) return;
            release.run();
        }
    }

    public interface EquipmentSender {

        default boolean requiresOwnerThread() {
            return true;
        }

        /**
         * Sends a read-only equipment template. Implementations must not mutate or retain it.
         */
        void send(Player recipient, Player target, ItemStack itemStack, int armorSlot);
    }

    public interface HeadTextures {

        String read(Player player);

        boolean apply(ItemStack itemStack, String texture);
    }

    public static final class Builder {

        private final Set<String> layers = new LinkedHashSet<>();
        private Selection<TaskScheduler> scheduler;
        private Selection<ChunkLoader> chunkLoader;
        private Selection<EquipmentSender> equipmentSender;
        private Selection<HeadTextures> headTextures;
        private boolean built;

        public void useScheduler(PlatformProvider provider, String description,
                                 TaskScheduler taskScheduler) {
            requireOpen();
            Selection<TaskScheduler> selection = selection(provider, description, taskScheduler);
            Selection<TaskScheduler> previous = scheduler;
            scheduler = choose("scheduler", previous, selection);

            if (scheduler == selection) {
                layers.add(provider.getId());
                if (previous != null) previous.value.close();
            } else {
                taskScheduler.close();
            }
        }

        public void useChunkLoader(PlatformProvider provider, String description,
                                   ChunkLoader chunkLoader) {
            requireOpen();
            Selection<ChunkLoader> selection = selection(provider, description, chunkLoader);
            this.chunkLoader = choose("chunk loader", this.chunkLoader, selection);
            if (this.chunkLoader == selection) layers.add(provider.getId());
        }

        public void useEquipmentSender(PlatformProvider provider, String description,
                                       EquipmentSender equipmentSender) {
            requireOpen();
            Selection<EquipmentSender> selection = selection(provider, description, equipmentSender);
            this.equipmentSender = choose("equipment sender", this.equipmentSender, selection);
            if (this.equipmentSender == selection) layers.add(provider.getId());
        }

        public void useHeadTextures(PlatformProvider provider, String description,
                                    HeadTextures headTextures) {
            requireOpen();
            Selection<HeadTextures> selection = selection(provider, description, headTextures);
            this.headTextures = choose("player-head textures", this.headTextures, selection);
            if (this.headTextures == selection) layers.add(provider.getId());
        }

        public boolean hasContribution(String providerId) {
            return layers.contains(providerId);
        }

        public PlatformRuntime build() {
            requireOpen();
            PlatformRuntime runtime = new PlatformRuntime(this);
            built = true;
            return runtime;
        }

        public void close() {
            if (built) return;
            built = true;
            if (scheduler != null) scheduler.value.close();
        }

        private <T> Selection<T> selection(PlatformProvider provider, String description, T value) {
            Objects.requireNonNull(provider, "provider");
            Objects.requireNonNull(value, "value");

            String id = provider.getId();
            if (id == null || id.trim().isEmpty()) {
                throw new IllegalArgumentException("Platform provider id cannot be empty");
            }
            if (description == null || description.trim().isEmpty()) {
                throw new IllegalArgumentException("Platform capability description cannot be empty");
            }

            return new Selection<>(id.trim(), provider.getPriority(), description.trim(), value);
        }

        private <T> Selection<T> choose(String capability, Selection<T> current,
                                        Selection<T> candidate) {
            if (current == null || candidate.priority > current.priority) return candidate;
            if (candidate.priority < current.priority) return current;

            throw new IllegalStateException(
                    "Ambiguous platform " + capability + ": "
                            + current.providerId + " and " + candidate.providerId
            );
        }

        private void requireOpen() {
            if (!built) return;
            throw new IllegalStateException("Platform runtime builder is closed");
        }
    }

    private static final class Selection<T> {

        private final String providerId;
        private final int priority;
        private final String description;
        private final T value;

        private Selection(String providerId, int priority, String description, T value) {
            this.providerId = providerId;
            this.priority = priority;
            this.description = description;
            this.value = value;
        }

        private String report() {
            return description + " [" + providerId + "]";
        }
    }
}
