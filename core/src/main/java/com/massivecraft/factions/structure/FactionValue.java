package com.massivecraft.factions.structure;

import com.massivecraft.factions.Faction;
import com.massivecraft.factions.GameTime;
import com.massivecraft.factions.config.AtlasConfig;
import com.massivecraft.factions.elapsed.objects.ItemValue;
import com.massivecraft.factions.objects.BlockCoordinates;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@Getter @Setter
public class FactionValue implements Comparable<FactionValue> {

    private long lastCheckTimeStamp, lastCheckValue;
    private transient volatile boolean scanIncomplete;

    private transient volatile long total, spawnerTotal, itemTotal, blockTotal = 0;

    private transient volatile int position;

    private Map<String, Integer> itemValue;
    private Map<String, Integer> blockValue;
    private Map<BlockCoordinates, FactionSpawnerValue> spawnerValues;
    private Map<EntityType, Integer> spawnerCount;

    private final String id, tag;

    public FactionValue(Faction faction) {
        this.itemValue = new HashMap<>();
        this.blockValue = new HashMap<>();
        this.spawnerValues = new HashMap<>();
        this.spawnerCount = new HashMap<>();

        this.tag = faction.getTag();
        this.id = faction.getId();
    }

    public boolean isVerified() {
        return lastCheckTimeStamp > 0 && !scanIncomplete;
    }

    public synchronized void normalize() {
        if (itemValue == null) itemValue = new HashMap<>();
        if (blockValue == null) blockValue = new HashMap<>();
        if (spawnerValues == null) spawnerValues = new HashMap<>();
        if (spawnerCount == null) spawnerCount = new HashMap<>();
    }

    public synchronized Map<String, Integer> getItemValue() {
        return new HashMap<>(itemValue);
    }

    public synchronized void setItemValue(Map<String, Integer> itemValue) {
        this.itemValue = itemValue == null ? new HashMap<>() : new HashMap<>(itemValue);
    }

    public synchronized Map<String, Integer> getBlockValue() {
        return new HashMap<>(blockValue);
    }

    public synchronized void setBlockValue(Map<String, Integer> blockValue) {
        this.blockValue = blockValue == null ? new HashMap<>() : new HashMap<>(blockValue);
    }

    public synchronized Map<BlockCoordinates, FactionSpawnerValue> getSpawnerValues() {
        Map<BlockCoordinates, FactionSpawnerValue> snapshot = new HashMap<>();

        for (Map.Entry<BlockCoordinates, FactionSpawnerValue> entry : spawnerValues.entrySet()) {
            FactionSpawnerValue value = entry.getValue();
            snapshot.put(entry.getKey(), value == null ? null : value.copy());
        }

        return snapshot;
    }

    public synchronized void setSpawnerValues(Map<BlockCoordinates, FactionSpawnerValue> spawnerValues) {
        this.spawnerValues = new HashMap<>();
        if (spawnerValues == null) return;

        for (Map.Entry<BlockCoordinates, FactionSpawnerValue> entry : spawnerValues.entrySet()) {
            FactionSpawnerValue value = entry.getValue();
            this.spawnerValues.put(entry.getKey(), value == null ? null : value.copy());
        }
    }

    public synchronized Map<EntityType, Integer> getSpawnerCount() {
        return new HashMap<>(spawnerCount);
    }

    public synchronized void setSpawnerCount(Map<EntityType, Integer> spawnerCount) {
        this.spawnerCount = spawnerCount == null ? new HashMap<>() : new HashMap<>(spawnerCount);
    }

    public synchronized void mergeBlockValue(String material, int amount) {
        blockValue.merge(material, amount, Integer::sum);
    }

    public synchronized void mergeItemValue(String item, int amount) {
        itemValue.merge(item, amount, Integer::sum);
    }

    public synchronized FactionSpawnerValue getSpawnerValue(BlockCoordinates coordinates) {
        FactionSpawnerValue value = spawnerValues.get(coordinates);
        return value == null ? null : value.copy();
    }

    public synchronized void putSpawnerValue(BlockCoordinates coordinates, FactionSpawnerValue value) {
        if (coordinates == null || value == null) return;

        spawnerValues.put(coordinates, value.copy());
    }

    public synchronized void addSpawnerValue(BlockCoordinates coordinates, EntityType type, int amount) {
        FactionSpawnerValue value = spawnerValues.get(coordinates);

        if (value == null || value.getEntityType() != type) {
            spawnerValues.put(coordinates, new FactionSpawnerValue(type, amount));
            return;
        }

        value.addSpawnerAmount(amount);
    }

    public synchronized void removeSpawnerValue(BlockCoordinates coordinates) {
        spawnerValues.remove(coordinates);
    }

    public synchronized long getDifferenceValue() {
        return isVerified() ? total - lastCheckValue : 0L;
    }

    public synchronized double getDifferencePercent() {
        return lastCheckValue > 0 ? getDifferenceValue() * 100.0D / lastCheckValue : 0.0D;
    }

    /**
     * @param type
     * @param potential Return the potential value at the 100%
     * @return
     */
    public synchronized double getSpawnerValue(EntityType type, boolean potential) {

        // Get Spawner Values that are only valued based on placement timestamp
        double value = 0;

        for (FactionSpawnerValue spawner : spawnerValues.values()) {

            if (spawner == null) continue;

            if (spawner.getEntityType() != type) continue;

            if (spawner.isMax()) {
                value += AtlasConfig.getInstance().getFactionTop().getSpawnerValues().get(spawner.getEntityType()) * spawner.getAmount();
                continue;
            }

            double percent;

            if (!potential) {

                percent = ((GameTime.millis() - spawner.getPlaced()) * 100)
                        / AtlasConfig.getInstance().getFactionTop().getTimeElapsedMillis();

                if (percent >= 100) {
                    percent = 100;
                    spawner.setMax(true);
                }
            } else {
                percent = 100;
            }

            value += (percent / 100) * AtlasConfig.getInstance().getFactionTop().getSpawnerValues().get(spawner.getEntityType()) * spawner.getAmount();
        }

        return value;
    }

    public synchronized double getBlockValue(Material block) {
        return blockValue.getOrDefault(block.name(), 0) * AtlasConfig.getInstance().getFactionTop().getBlockValues().get(block);
    }

    public synchronized double getItemValue(String item) {
        return itemValue.getOrDefault(item, 0) * AtlasConfig.getInstance().getFactionTop().getItemValues().get(item).getPrice();
    }

    public synchronized long calculatePotential() {

        long value = 0;

        for (Map.Entry<String, Integer> data : itemValue.entrySet()) {
            ItemValue item = AtlasConfig.getInstance().getFactionTop().getItemValues().get(data.getKey());
            if (item == null) continue;
            double count = item.getPrice() * data.getValue();
            value += count;
        }

        for (Map.Entry<String, Integer> data : blockValue.entrySet()) {
            Material material = Material.getMaterial(data.getKey());
            if (material == null) continue;
            double count = AtlasConfig.getInstance().getFactionTop().getBlockValues()
                    .getOrDefault(material, 0D) * data.getValue();
            value += count;
        }

        spawnerCount.clear();

        for (FactionSpawnerValue spawner : spawnerValues.values()) {
            if (spawner == null || spawner.getEntityType() == null) continue;

            spawnerCount.put(spawner.getEntityType(), spawnerCount.getOrDefault(spawner.getEntityType(), 0) + spawner.getAmount());

            double count = AtlasConfig.getInstance().getFactionTop().getSpawnerValues().getOrDefault(spawner.getEntityType(), 0D) * spawner.getAmount();
            value += count;
        }

        return value;
    }

    public synchronized long calculate() {

        long value = 0;

        itemTotal = 0;
        blockTotal = 0;
        spawnerTotal = 0;

        for (Map.Entry<String, Integer> data : itemValue.entrySet()) {

            ItemValue item = AtlasConfig.getInstance().getFactionTop().getItemValues().get(data.getKey());
            if (item == null) continue;
            double count = item.getPrice() * data.getValue();

            value += count;
            itemTotal += count;
        }

        for (Map.Entry<String, Integer> data : blockValue.entrySet()) {

            Material material = Material.getMaterial(data.getKey());
            if (material == null) continue;
            double count = AtlasConfig.getInstance().getFactionTop().getBlockValues()
                    .getOrDefault(material, 0D) * data.getValue();

            value += count;
            blockTotal += count;
        }

        this.spawnerCount.clear();

        Iterator<Map.Entry<BlockCoordinates, FactionSpawnerValue>> iterator = spawnerValues.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<BlockCoordinates, FactionSpawnerValue> data = iterator.next();

            FactionSpawnerValue spawner = data.getValue();

            if (spawner == null || spawner.getEntityType() == null) {
                iterator.remove();
                continue;
            }

            spawnerCount.put(spawner.getEntityType(), spawnerCount.getOrDefault(spawner.getEntityType(), 0) + spawner.getAmount());

            if (spawner.isMax()) {

                double count = AtlasConfig.getInstance().getFactionTop().getSpawnerValues().getOrDefault(spawner.getEntityType(), 0D) * spawner.getAmount();

                value += count;
                spawnerTotal += count;
                continue;
            }

            long percent = ((GameTime.millis() - spawner.getPlaced()) * 100)
                    / AtlasConfig.getInstance().getFactionTop().getTimeElapsedMillis();

            if (percent >= 100) {

                percent = 100;
                spawner.setMax(true);
            }

            double count = (AtlasConfig.getInstance().getFactionTop().getSpawnerValues().getOrDefault(spawner.getEntityType(), 0D) * spawner.getAmount() / 100 * percent);

            value += count;
            spawnerTotal += count;
        }

        this.total = value;

        return value;
    }

    @Override
    public int compareTo(FactionValue other) {
        int comparison = Long.compare(calculate(), other.calculate());
        return comparison != 0 ? comparison : id.compareTo(other.id);
    }
}
