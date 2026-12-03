package com.massivecraft.factions.listeners;

import com.massivecraft.factions.elapsed.objects.RegionSelection;
import com.massivecraft.factions.objects.ChunkCoordinates;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class FactionRegionListenerStateTest {

    @AfterEach
    void tearDown() {
        FactionRegionListener.clearAll();
    }

    @Test
    void selectionStateIsOwnedAndClearedByPlayerId() {
        UUID playerId = UUID.randomUUID();
        RegionSelection selection = FactionRegionListener.getOrCreateSelection(playerId);

        assertSame(selection, FactionRegionListener.getSelection(playerId));
        assertEquals(1, FactionRegionListener.getSelectionCount());

        FactionRegionListener.clearPlayer(playerId);

        assertNull(FactionRegionListener.getSelection(playerId));
        assertEquals(0, FactionRegionListener.getSelectionCount());
    }

    @Test
    void differentPlayersCanUpdateTheirOwnSelectionsTogether() throws Exception {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<RegionSelection> first = executor.submit(() -> createSelection(
                    firstPlayer,
                    "first",
                    1
            ));
            Future<RegionSelection> second = executor.submit(() -> createSelection(
                    secondPlayer,
                    "second",
                    10
            ));
            RegionSelection firstSelection = first.get();
            RegionSelection secondSelection = second.get();

            assertSame(firstSelection, FactionRegionListener.getSelection(firstPlayer));
            assertSame(secondSelection, FactionRegionListener.getSelection(secondPlayer));
            assertEquals("first", firstSelection.getMin().getWorld());
            assertEquals("second", secondSelection.getMin().getWorld());
            assertEquals(2, FactionRegionListener.getSelectionCount());
        } finally {
            executor.shutdownNow();
        }
    }

    private RegionSelection createSelection(UUID playerId, String world, int start) {
        RegionSelection selection = FactionRegionListener.getOrCreateSelection(playerId);
        selection.setCorner1(new ChunkCoordinates(start, start, world));
        selection.setCorner2(new ChunkCoordinates(start + 1, start + 1, world));
        return selection;
    }
}
