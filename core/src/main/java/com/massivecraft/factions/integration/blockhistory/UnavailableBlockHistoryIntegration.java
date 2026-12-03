package com.massivecraft.factions.integration.blockhistory;

import org.bukkit.block.Block;

import java.util.Collections;
import java.util.List;

final class UnavailableBlockHistoryIntegration implements BlockHistoryIntegration {

    @Override
    public String getId() {
        return "unavailable";
    }

    @Override
    public List<BlockHistoryEntry> lookup(Block block, int time) {
        return Collections.emptyList();
    }

    @Override
    public String getIntegrationName() {
        return "Unavailable";
    }
}
