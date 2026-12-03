package com.massivecraft.factions.persist.store.backend;

import com.massivecraft.factions.persist.store.misc.MiscDataStore;
import com.massivecraft.factions.persist.store.records.FactionRecordsStore;
import com.massivecraft.factions.persist.store.board.BoardStore;
import com.massivecraft.factions.persist.store.factions.FactionsStore;
import com.massivecraft.factions.persist.store.fplayers.FPlayersStore;

public interface StorageBackend {

    MiscDataStore createMiscDataStore();

    BoardStore createBoardStore();

    FPlayersStore createFPlayersStore();

    FactionsStore createFactionsStore();

    FactionRecordsStore createRecordsStore();

    String getName();
}
