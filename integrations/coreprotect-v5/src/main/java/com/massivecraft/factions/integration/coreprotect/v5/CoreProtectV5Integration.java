package com.massivecraft.factions.integration.coreprotect.v5;

import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryEntry;
import com.massivecraft.factions.integration.blockhistory.BlockHistoryIntegration;
import net.coreprotect.CoreProtect;
import net.coreprotect.CoreProtectAPI;
import org.bukkit.Material;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class CoreProtectV5Integration implements BlockHistoryIntegration {

    private static final int MINIMUM_API_VERSION = 5;

    private final CoreProtectAPI api;
    private final String dependencyVersion;

    public CoreProtectV5Integration(Object dependency, String dependencyVersion) {
        if (!(dependency instanceof CoreProtect)) {
            throw new IntegrationException("Detected CoreProtect plugin has an incompatible main class");
        }

        this.dependencyVersion = Objects.requireNonNull(dependencyVersion, "dependencyVersion");
        this.api = ((CoreProtect) dependency).getAPI();
        if (api == null || !api.isEnabled()) {
            throw new IntegrationException("CoreProtect API is not enabled");
        }
        if (api.APIVersion() < MINIMUM_API_VERSION) {
            throw new IntegrationException(
                    "CoreProtect API " + api.APIVersion() + " is older than required API 5"
            );
        }
    }

    @Override
    public String getId() {
        return "coreprotect-api-v5";
    }

    @Override
    public List<BlockHistoryEntry> lookup(Block block, int time) {
        if (block == null || time < 0) return Collections.emptyList();

        List<String[]> rows = api.blockLookup(block, time);
        if (rows == null || rows.isEmpty()) return Collections.emptyList();

        List<BlockHistoryEntry> entries = new ArrayList<>(rows.size());
        for (String[] row : rows) {
            BlockHistoryEntry entry = parse(row);
            if (entry != null) entries.add(entry);
        }

        return Collections.unmodifiableList(entries);
    }

    @Override
    public String getIntegrationName() {
        return "CoreProtect " + dependencyVersion + " (API " + api.APIVersion() + ")";
    }

    private BlockHistoryEntry parse(String[] row) {
        if (row == null || row.length == 0) return null;

        try {
            CoreProtectAPI.ParseResult result = api.parseResult(row);
            if (result == null) return null;

            Material type = result.getType();
            return new BlockHistoryEntry(
                    Long.parseLong(row[0]),
                    result.getActionString(),
                    result.getPlayer(),
                    type == null ? "" : type.name().toLowerCase(Locale.ENGLISH)
            );
        } catch (IllegalArgumentException | IndexOutOfBoundsException failure) {
            return null;
        }
    }
}
