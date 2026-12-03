package com.massivecraft.factions.util;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TickWorkDistributorTest {

    @Test
    void distributesEveryValueOncePerCycle() {
        TickWorkDistributor<Integer> distributor = new TickWorkDistributor<>(4);

        for (int value = 0; value < 10; value++) {
            assertTrue(distributor.add(value));
        }

        List<Integer> processed = new ArrayList<>();
        List<Integer> batchSizes = new ArrayList<>();

        for (int partition = 0; partition < 4; partition++) {
            List<Integer> batch = distributor.nextBatch();
            processed.addAll(batch);
            batchSizes.add(batch.size());
        }

        assertEquals(10, processed.size());
        assertEquals(10, new HashSet<>(processed).size());
        assertEquals(Arrays.asList(3, 3, 2, 2), batchSizes);
    }

    @Test
    void rejectsDuplicatesAndRemovesFromAssignedPartition() {
        TickWorkDistributor<String> distributor = new TickWorkDistributor<>(2);

        assertTrue(distributor.add("alpha"));
        assertFalse(distributor.add("alpha"));
        assertTrue(distributor.add("beta"));
        assertTrue(distributor.remove("alpha"));
        assertFalse(distributor.remove("alpha"));

        Set<String> remaining = new HashSet<>();
        remaining.addAll(distributor.nextBatch());
        remaining.addAll(distributor.nextBatch());

        assertEquals(new HashSet<>(Arrays.asList("beta")), remaining);
    }

    @Test
    void returnedBatchesAreStableImmutableSnapshots() {
        TickWorkDistributor<String> distributor = new TickWorkDistributor<>(1);
        distributor.add("alpha");

        List<String> firstBatch = distributor.nextBatch();
        distributor.remove("alpha");
        distributor.add("beta");

        assertEquals(Arrays.asList("alpha"), firstBatch);
        assertThrows(UnsupportedOperationException.class, () -> firstBatch.add("other"));
        assertEquals(Arrays.asList("beta"), distributor.nextBatch());
    }

    @Test
    void clearResetsMembershipAndCycle() {
        TickWorkDistributor<Integer> distributor = new TickWorkDistributor<>(3);
        distributor.add(1);
        distributor.add(2);
        distributor.nextBatch();

        distributor.clear();

        assertEquals(0, distributor.size());
        assertTrue(distributor.nextBatch().isEmpty());
        assertTrue(distributor.add(1));
    }

    @Test
    void requiresAtLeastOnePartitionAndNonNullValues() {
        assertThrows(IllegalArgumentException.class, () -> new TickWorkDistributor<>(0));

        TickWorkDistributor<String> distributor = new TickWorkDistributor<>(1);
        assertThrows(NullPointerException.class, () -> distributor.add(null));
    }
}
