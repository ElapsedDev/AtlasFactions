package com.massivecraft.factions.integration.blockhistory;

import com.massivecraft.factions.integration.IntegrationAdapter;
import org.bukkit.block.Block;

import java.util.List;

public interface BlockHistoryIntegration extends IntegrationAdapter {

    List<BlockHistoryEntry> lookup(Block block, int time);

    String getIntegrationName();

    @Override
    default String getName() {
        return getIntegrationName();
    }
}
