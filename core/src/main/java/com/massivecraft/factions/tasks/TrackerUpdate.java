package com.massivecraft.factions.tasks;

import com.massivecraft.factions.FPlayers;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.elapsed.objects.CachedPlayers;
import com.massivecraft.factions.platform.Platform;
import com.massivecraft.factions.platform.PlatformRuntime;
import com.massivecraft.factions.relation.Relation;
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

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.logging.Level;

public class TrackerUpdate implements Runnable {

    private static final int UPDATE_PARTITIONS = 20;

    private static final ConcurrentMap<String, UUID> FOCUS = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, CachedPlayers> TRACKING = new ConcurrentHashMap<>();
    private static final ConcurrentMap<VisualPair, Long> VISUAL_EQUIPMENT = new ConcurrentHashMap<>();

    private static volatile boolean visualsEnabled;

    private volatile long tick;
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

    public static boolean toggleFocus(Faction faction, UUID targetId, String targetName) {
        return FOCUS.compute(faction.getId(), (id, current) -> {
            boolean active = !targetId.equals(current);
            faction.setFocused(active ? targetName : null);
            return active ? targetId : null;
        }) != null;
    }

    public static UUID getFocusedPlayer(String factionId) {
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
        clearPlayer(playerId, null);
    }

    public static void clearPlayer(UUID playerId, Factions factions) {
        if (playerId == null) return;

        TRACKING.remove(playerId);
        VISUAL_EQUIPMENT.keySet().removeIf(pair ->
                playerId.equals(pair.recipient) || playerId.equals(pair.target)
        );

        for (Map.Entry<String, UUID> focus : FOCUS.entrySet()) {
            if (!playerId.equals(focus.getValue())) continue;
            FOCUS.computeIfPresent(focus.getKey(), (id, current) -> {
                if (!playerId.equals(current)) return current;
                if (factions != null && factions.isValidFactionId(id)) {
                    factions.getFactionById(id).setFocused(null);
                }
                return null;
            });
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

        VISUAL_EQUIPMENT.forEach((pair, lastUpdate) -> restore(pair, lastUpdate, scheduler));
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
        TaskScheduler scheduler = Platform.get().getTaskScheduler();

        // Each source refreshes once per partition cycle. Restore armor after a complete missed cycle.
        if (++tick % UPDATE_PARTITIONS == 0 && !VISUAL_EQUIPMENT.isEmpty()) {
            long cutoff = tick - UPDATE_PARTITIONS;
            VISUAL_EQUIPMENT.forEach((pair, lastUpdate) -> {
                if (lastUpdate < cutoff) restore(pair, lastUpdate, scheduler);
            });
        }

        for (String factionId : focusedFactions.nextBatch()) {
            UUID targetId = getFocusedPlayer(factionId);
            if (targetId == null) continue;
            if (!Factions.getInstance().isValidFactionId(factionId)) {
                FOCUS.remove(factionId, targetId);
                focusedFactions.remove(factionId);
                continue;
            }

            Player target = Bukkit.getPlayer(targetId);
            if (target == null) continue;

            scheduler.runForEntity(
                    "tracker-focus-" + targetId,
                    target,
                    () -> updateFocusedFaction(factionId, target, scheduler)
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
                    () -> updateTrackedPlayer(player)
            );
        }
    }

    private void updateFocusedFaction(String factionId, Player target, TaskScheduler scheduler) {
        UUID targetId = target.getUniqueId();
        if (!visualsEnabled || !target.isOnline() || !targetId.equals(FOCUS.get(factionId))) return;

        for (Entity entity : target.getNearbyEntities(32, 55, 32)) {
            if (!(entity instanceof Player)) continue;

            Player viewer = (Player) entity;
            onOwner(scheduler, viewer, "tracker-focus-viewer", () -> {
                if (!visualsEnabled || !viewer.isOnline() || !targetId.equals(FOCUS.get(factionId))) return;
                if (!factionId.equals(FPlayers.getInstance().getByPlayer(viewer).getFactionId())) return;
                if (Bukkit.getPlayer(targetId) == target) highlight(viewer, target, focusedEquipment);
            });
        }
    }

    private void updateTrackedPlayer(Player player) {
        UUID playerId = player.getUniqueId();

        if (!player.isOnline()) {
            untrack(playerId);
            trackedPlayers.remove(playerId);
            return;
        }

        CachedPlayers cachedPlayers = getTrackedPlayers(playerId);
        if (cachedPlayers == null || !visualsEnabled) return;

        String factionId = FPlayers.getInstance().getByPlayer(player).getFactionId();
        UUID focused = factionId == null ? null : FOCUS.get(factionId);
        for (Map.Entry<UUID, Relation> entry : cachedPlayers.getPlayers().entrySet()) {
            UUID targetId = entry.getKey();
            if (targetId == null || entry.getValue() == null || targetId.equals(focused)) continue;

            Player target = Bukkit.getPlayer(targetId);
            if (target == null) continue;

            ArmorTemplate equipment = relationEquipment.getOrDefault(
                    entry.getValue(), relationEquipment.get(Relation.NEUTRAL));
            highlight(player, target, equipment);
        }
    }

    private void highlight(Player viewer, Player target, ArmorTemplate equipment) {
        // A send can fail after updating only some slots. Keep the pair restorable in that case.
        VISUAL_EQUIPMENT.put(new VisualPair(viewer.getUniqueId(), target.getUniqueId()), tick);
        equipment.send(Platform.get(), viewer, target);
    }

    private <T> void reconcile(TickWorkDistributor<T> distributor, Set<T> current) {
        for (T value : current) {
            distributor.add(value);
        }

        for (T value : distributor.snapshot()) {
            if (!current.contains(value)) distributor.remove(value);
        }
    }

    private static void restore(VisualPair pair, Long lastUpdate, TaskScheduler scheduler) {
        Player viewer = Bukkit.getPlayer(pair.recipient);
        Player target = Bukkit.getPlayer(pair.target);
        if (viewer == null || target == null) {
            VISUAL_EQUIPMENT.remove(pair, lastUpdate);
            return;
        }

        onOwner(scheduler, target, "tracker-equipment-capture", () -> {
            if (!lastUpdate.equals(VISUAL_EQUIPMENT.get(pair)) || !target.isOnline()) return;
            ArmorTemplate equipment = ArmorTemplate.capture(target);
            onOwner(scheduler, viewer, "tracker-equipment-restore", () -> {
                // A refresh can supersede the capture while it travels between regions.
                if (!lastUpdate.equals(VISUAL_EQUIPMENT.get(pair)) || !viewer.isOnline()) return;
                if (Bukkit.getPlayer(pair.target) != target) return;

                equipment.send(Platform.get(), viewer, target);
                VISUAL_EQUIPMENT.remove(pair, lastUpdate);
            });
        });
    }

    private static void onOwner(TaskScheduler scheduler, Player player, String name, Runnable task) {
        try {
            if (scheduler.isOwnedByCurrentThread(player)) {
                task.run();
            } else if (visualsEnabled) {
                scheduler.runForEntity(name + "-" + player.getUniqueId(), player, task);
            }
        } catch (RuntimeException failure) {
            FactionsPlugin.getInstance().getLogger().log(Level.WARNING,
                    "Failed " + name + " for " + player.getUniqueId() + ".", failure);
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
