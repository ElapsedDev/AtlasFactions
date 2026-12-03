package com.massivecraft.factions.persist.store.records;

import com.massivecraft.factions.modules.records.FactionRecords;
import com.massivecraft.factions.persist.store.Store;

import java.util.Map;

public interface FactionRecordsStore extends Store<Map<String, FactionRecords>> {}