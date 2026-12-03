package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FPlayer;
import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.elapsed.objects.CachedPlayers;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.spi.AsyncExecutor;
import com.massivecraft.factions.spi.TaskScheduler;
import com.massivecraft.factions.util.TickWorkDistributor;
import lombok.Value;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class TrackerUpdate implements Runnable {

    private static final int UPDATE_PARTITIONS = 20;

    private static final ConcurrentMap<String, UUID> FOCUS = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, CachedPlayers> TRACKING = new ConcurrentHashMap<>();
    private static final Set<VisualPair> VISUAL_EQUIPMENT = ConcurrentHashMap.newKeySet();

    private static volatile boolean visualsEnabled;

    private final TickWorkDistributor<String> focusedFactions =
            new TickWorkDistributor<>(UPDATE_PARTITIONS);
    private final TickWorkDistributor<UUID> trackedPlayers =
            new TickWorkDistributor<>(UPDATE_PARTITIONS);
    private final Map<Relation, ArmorTemplate> relationEquipment;
    private final ArmorTemplate focusedEquipment;

    public TrackerUpdate() {
        this.relationEquipment = new EnumMap<>(Relation.class);
        this.relationEquipment.put(Relation.MEMBER, new ArmorTemplate(Color.fromRGB(35, 239, 55)));
        this.relationEquipment.put(Relation.ALLY, new ArmorTemplate(Color.fromRGB(255, 76, 236)));
        this.relationEquipment.put(Relation.TRUCE, new ArmorTemplate(Color.fromRGB(0, 255, 230)));
        this.relationEquipment.put(Relation.NEUTRAL, new ArmorTemplate(Color.fromRGB(242, 242, 242)));
        this.relationEquipment.put(Relation.ENEMY, new ArmorTemplate(Color.fromRGB(255, 25, 25)));
        this.focusedEquipment = new ArmorTemplate(Color.fromRGB(255, 241, 51));
    }

    public static void focus(String factionId, UUID playerId) {
        FOCUS.put(factionId, playerId);
    }

    public static void unfocus(String factionId) {
        FOCUS.remove(factionId);
    }

    static UUID getFocusedPlayer(String factionId) {
        return FOCUS.get(factionId);
    }

    static void track(UUID playerId, CachedPlayers players) {
        TRACKING.put(playerId, players);
    }

    static void untrack(UUID playerId) {
        TRACKING.remove(playerId);
    }

    static CachedPlayers getTrackedPlayers(UUID playerId) {
        return TRACKING.get(playerId);
    }

    public static void clearPlayer(UUID playerId) {
        if (playerId == null) return;

        TRACKING.remove(playerId);
        VISUAL_EQUIPMENT.removeIf(pair ->
                playerId.equals(pair.recipient) || playerId.equals(pair.target)
        );

        for (Map.Entry<String, UUID> focus : FOCUS.entrySet()) {
            if (playerId.equals(focus.getValue())) FOCUS.remove(focus.getKey(), playerId);
        }
    }

    public static void clearAll() {
        FOCUS.clear();
        TRACKING.clear();
        VISUAL_EQUIPMENT.clear();
    }

    public static void initialize() {
        visualsEnabled = true;
    }

    public static void shutdown(TaskScheduler scheduler) {
        visualsEnabled = false;

        Set<VisualPair> visuals = new HashSet<>(VISUAL_EQUIPMENT);
        VISUAL_EQUIPMENT.removeAll(visuals);
        restore(visuals, scheduler);
    }

    static int getFocusedFactionCount() {
        return FOCUS.size();
    }

    static int getTrackedPlayerCount() {
        return TRACKING.size();
    }

    static int getVisualEquipmentCount() {
        return VISUAL_EQUIPMENT.size();
    }

    @Override
    public void run() {
        reconcile(focusedFactions, FOCUS.keySet());
        reconcile(trackedPlayers, TRACKING.keySet());
        Set<UUID> focusedTargets = new HashSet<>(FOCUS.values());
        TaskScheduler scheduler = FactionsPlugin.getInstance().getTaskScheduler();

        for (String factionId : focusedFactions.nextBatch()) {
            UUID targetId = getFocusedPlayer(factionId);
            Player target = targetId == null ? null : Bukkit.getPlayer(targetId);

            if (target == null) continue;

            scheduler.runForEntity(
                    "tracker-focus-" + targetId,
                    target,
                    () -> updateFocusedFaction(factionId, target)
            );
        }

        for (UUID playerId : trackedPlayers.nextBatch()) {
            Player player = Bukkit.getPlayer(playerId);

            if (player == null) {
                untrack(playerId);
                trackedPlayers.remove(playerId);
                continue;
            }

            scheduler.runForEntity(
                    "tracker-player-" + playerId,
                    player,
                    () -> updateTrackedPlayer(player, focusedTargets)
            );
        }
    }

    private void updateFocusedFaction(String factionId, Player target) {
        if (!target.isOnline()) return;

        Factions factions = Factions.getInstance();

        if (!factions.isValidFactionId(factionId)) {
            unfocus(factionId);
            focusedFactions.remove(factionId);
            return;
        }

        Faction faction = factions.getFactionById(factionId);

        List<ArmorPacketRequest> packets = new ArrayList<>();

        for (Entity entity : target.getNearbyEntities(32, 55, 32)) {
            if (!(entity instanceof Player)) continue;

            Player player = (Player) entity;
            FPlayer fPlayer = FPlayers.getInstance().getByPlayer(player);

            if (!fPlayer.getFaction().getId().equalsIgnoreCase(faction.getId())) continue;

            packets.add(new ArmorPacketRequest(player, target, focusedEquipment));
        }

        sendPackets(packets);
    }

    private void updateTrackedPlayer(Player player, Set<UUID> focusedTargets) {
        UUID playerId = player.getUniqueId();

        if (!player.isOnline()) {
            untrack(playerId);
            trackedPlayers.remove(playerId);
            return;
        }

        CachedPlayers cachedPlayers = getTrackedPlayers(playerId);

        if (cachedPlayers == null) return;

        List<ArmorPacketRequest> packets = new ArrayList<>();

        for (Map.Entry<UUID, Relation> cachedData : cachedPlayers.getPlayers().entrySet()) {

            if (cachedData == null || cachedData.getKey() == null || cachedData.getValue() == null) continue;
            if (focusedTargets.contains(cachedData.getKey())) continue;

            Player cachedPlayer = Bukkit.getPlayer(cachedData.getKey());

            if (cachedPlayer == null || !cachedPlayer.isOnline()) continue;

            ArmorTemplate equipment = relationEquipment.get(cachedData.getValue());

            if (equipment == null) equipment = relationEquipment.get(Relation.NEUTRAL);

            packets.add(new ArmorPacketRequest(player, cachedPlayer, equipment));
        }

        sendPackets(packets);
    }

    private void sendPackets(List<ArmorPacketRequest> packets) {
        if (packets.isEmpty() || !visualsEnabled) return;

        for (ArmorPacketRequest packet : packets) {
            VISUAL_EQUIPMENT.add(packet.pair);
        }

        PlatformRuntime platform = Platform.get();

        AsyncExecutor.runPacket("tracker-packets", () -> {
            for (ArmorPacketRequest packet : packets) {
                if (!visualsEnabled || !VISUAL_EQUIPMENT.contains(packet.pair)) continue;

                packet.send(platform);
            }
        });
    }

    private <T> void reconcile(TickWorkDistributor<T> distributor, Set<T> current) {
        for (T value : current) {
            distributor.add(value);
        }

        for (T value : distributor.snapshot()) {
            if (!current.contains(value)) distributor.remove(value);
        }
    }

    private static void restore(Set<VisualPair> visuals, TaskScheduler scheduler) {
        CountDownLatch completion = new CountDownLatch(visuals.size());

        for (VisualPair visual : visuals) {
            Player recipient = Bukkit.getPlayer(visual.recipient);
            Player target = Bukkit.getPlayer(visual.target);

            if (recipient == null || target == null) {
                completion.countDown();
                continue;
            }

            Runnable capture = () -> {
                try {
                    ArmorTemplate equipment = ArmorTemplate.capture(target);
                    PlatformRuntime platform = Platform.get();

                    AsyncExecutor.runPacket(
                            "tracker-equipment-restore-" + visual.recipient + '-' + visual.target,
                            () -> {
                                if (VISUAL_EQUIPMENT.contains(visual)) return;
                                if (!recipient.isOnline() || !target.isOnline()) return;

                                equipment.send(platform, recipient, target);
                            }
                    );
                } catch (RuntimeException exception) {
                    FactionsPlugin.getInstance().getLogger().log(
                            Level.WARNING,
                            "Failed to restore tracker equipment for " + visual.target + ".",
                            exception
                    );
                } finally {
                    completion.countDown();
                }
            };

            try {
                if (scheduler.isOwnedByCurrentThread(target)) {
                    capture.run();
                } else {
                    scheduler.runForEntity(
                            "tracker-equipment-capture-" + visual.target,
                            target,
                            capture
                    );
                }
            } catch (RuntimeException exception) {
                FactionsPlugin.getInstance().getLogger().log(
                        Level.WARNING,
                        "Failed to schedule tracker equipment cleanup for " + visual.target + ".",
                        exception
                );
                completion.countDown();
            }
        }

        if (completion.getCount() == 0L) return;

        try {
            if (!completion.await(1L, TimeUnit.SECONDS)) {
                FactionsPlugin.getInstance().getLogger().warning(
                        "Timed out waiting for " + completion.getCount()
                                + " tracker equipment cleanup task(s)."
                );
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private static final class ArmorPacketRequest {

        private final Player recipient;
        private final Player target;
        private final ArmorTemplate equipment;
        private final VisualPair pair;

        private ArmorPacketRequest(Player recipient, Player target, ArmorTemplate equipment) {
            this.recipient = recipient;
            this.target = target;
            this.equipment = equipment;
            this.pair = new VisualPair(recipient.getUniqueId(), target.getUniqueId());
        }

        private void send(PlatformRuntime platform) {
            equipment.send(platform, recipient, target);
        }
    }

    private static final class ArmorTemplate {

        private final ItemStack helmet;
        private final ItemStack chest;
        private final ItemStack leggings;
        private final ItemStack boots;

        private ArmorTemplate(Color color) {
            this.helmet = createItem(Material.LEATHER_HELMET, color);
            this.chest = createItem(Material.LEATHER_CHESTPLATE, color);
            this.leggings = createItem(Material.LEATHER_LEGGINGS, color);
            this.boots = createItem(Material.LEATHER_BOOTS, color);
        }

        private ArmorTemplate(ItemStack helmet, ItemStack chest, ItemStack leggings,
                              ItemStack boots) {
            this.helmet = copy(helmet);
            this.chest = copy(chest);
            this.leggings = copy(leggings);
            this.boots = copy(boots);
        }

        private void send(PlatformRuntime platform, Player recipient, Player target) {
            platform.sendArmorUpdate(recipient, target, helmet, 4);
            platform.sendArmorUpdate(recipient, target, chest, 3);
            platform.sendArmorUpdate(recipient, target, leggings, 2);
            platform.sendArmorUpdate(recipient, target, boots, 1);
        }

        private static ArmorTemplate capture(Player player) {
            return new ArmorTemplate(
                    player.getInventory().getHelmet(),
                    player.getInventory().getChestplate(),
                    player.getInventory().getLeggings(),
                    player.getInventory().getBoots()
            );
        }

        private static ItemStack copy(ItemStack itemStack) {
            return itemStack == null ? new ItemStack(Material.AIR) : itemStack.clone();
        }

        private static ItemStack createItem(Material material, Color color) {
            ItemStack itemStack = new ItemStack(material);
            LeatherArmorMeta itemMeta = (LeatherArmorMeta) itemStack.getItemMeta();

            if (itemMeta == null) {
                throw new IllegalStateException("Unable to create tracker armor for " + material);
            }

            itemMeta.setColor(color);
            itemStack.setItemMeta(itemMeta);
            return itemStack;
        }
    }

    @Value
    private static class VisualPair {
        UUID recipient;
        UUID target;
    }
}
