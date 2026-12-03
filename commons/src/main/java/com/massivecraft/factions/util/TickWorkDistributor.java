package com.massivecraft.factions.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Distributes unique values across a fixed number of partitions and returns one immutable
 * partition snapshot at a time.
 */
public final class TickWorkDistributor<T> {

    private final List<Set<T>> partitions;
    private final Map<T, Integer> memberships;

    private int cursor;

    public TickWorkDistributor(int partitionCount) {
        if (partitionCount < 1) {
            throw new IllegalArgumentException("partitionCount must be at least 1");
        }

        this.partitions = new ArrayList<>(partitionCount);
        this.memberships = new HashMap<>();

        for (int index = 0; index < partitionCount; index++) {
            partitions.add(new LinkedHashSet<>());
        }
    }

    public synchronized boolean add(T value) {
        Objects.requireNonNull(value, "value");

        if (memberships.containsKey(value)) return false;

        int partition = findSmallestPartition();
        partitions.get(partition).add(value);
        memberships.put(value, partition);
        return true;
    }

    public synchronized boolean remove(T value) {
        Integer partition = memberships.remove(value);

        if (partition == null) return false;

        return partitions.get(partition).remove(value);
    }

    public synchronized List<T> nextBatch() {
        List<T> batch = new ArrayList<>(partitions.get(cursor));
        cursor = (cursor + 1) % partitions.size();
        return Collections.unmodifiableList(batch);
    }

    public synchronized List<T> snapshot() {
        List<T> values = new ArrayList<>(memberships.size());

        for (Set<T> partition : partitions) {
            values.addAll(partition);
        }

        return Collections.unmodifiableList(values);
    }

    public synchronized void clear() {
        for (Set<T> partition : partitions) {
            partition.clear();
        }

        memberships.clear();
        cursor = 0;
    }

    public synchronized int size() {
        return memberships.size();
    }

    public int getPartitionCount() {
        return partitions.size();
    }

    private int findSmallestPartition() {
        int smallestIndex = 0;
        int smallestSize = partitions.get(0).size();

        for (int index = 1; index < partitions.size(); index++) {
            int candidateSize = partitions.get(index).size();

            if (candidateSize >= smallestSize) continue;

            smallestIndex = index;
            smallestSize = candidateSize;
        }

        return smallestIndex;
    }
}
