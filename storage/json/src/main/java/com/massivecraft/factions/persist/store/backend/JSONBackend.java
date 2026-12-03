package com.massivecraft.factions.persist.store.backend;

import com.google.gson.Gson;
import com.massivecraft.factions.persist.store.board.BoardStore;
import com.massivecraft.factions.persist.store.board.JSONBoardStore;
import com.massivecraft.factions.persist.store.factions.FactionsStore;
import com.massivecraft.factions.persist.store.factions.JSONFactionsStore;
import com.massivecraft.factions.persist.store.fplayers.FPlayersStore;
import com.massivecraft.factions.persist.store.fplayers.JSONFPlayersStore;
import com.massivecraft.factions.persist.store.misc.JSONMiscDataStore;
import com.massivecraft.factions.persist.store.records.FactionRecordsStore;
import com.massivecraft.factions.persist.store.records.JSONFactionRecordsStore;
import com.massivecraft.factions.storage.json.OrderedJsonWriter;

import java.io.File;

public class JSONBackend implements StorageBackend {

    private final File dataDirectory;
    private final Gson gson;
    private final OrderedJsonWriter writer;

    public JSONBackend(File dataDirectory, Gson gson, OrderedJsonWriter writer) {
        this.dataDirectory = dataDirectory;
        this.gson = gson;
        this.writer = writer;
    }

    @Override
    public JSONMiscDataStore createMiscDataStore() {
        return new JSONMiscDataStore(
                new File(dataDirectory, "misc_data.json"),
                gson,
                writer
        );
    }

    @Override
    public FactionRecordsStore createRecordsStore() {
        return new JSONFactionRecordsStore(
                new File(dataDirectory, "faction_actions.json"),
                gson,
                writer
        );
    }

    @Override
    public BoardStore createBoardStore( ) {
        return new JSONBoardStore(
                new File(dataDirectory, "board.json"),
                gson,
                writer
        );
    }

    @Override
    public FPlayersStore createFPlayersStore() {
        return new JSONFPlayersStore(
                new File(dataDirectory, "players.json"),
                gson,
                writer
        );
    }

    @Override
    public FactionsStore createFactionsStore() {
        return new JSONFactionsStore(
                new File(dataDirectory, "factions.json"),
                gson,
                writer
        );
    }

    @Override
    public String getName() {
        return "JSON";
    }
}
