package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import com.massivecraft.factions.config.adapter.FactionTopAdapter;
import com.massivecraft.factions.elapsed.objects.ItemValue;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Getter
public final class FactionTopSettings {

    @ConfigValue(value = "factiontop-settings.history.enabled", file = "factions.yml")
    private boolean historyEnabled = true;

    @ConfigValue(value = "factiontop-settings.history.limit", file = "factions.yml")
    private int historyLimit = 96;

    @ConfigValue(value = "factiontop-settings.history.max-gap-seconds", file = "factions.yml")
    private int maxGapSeconds = 2700;

    @ConfigValue(value = "factiontop-settings.history.open-menu", file = "factions.yml")
    private boolean openMenu = false;

    @ConfigValue(value = "factiontop-settings.history.categories", file = "factions.yml")
    private List<String> categories = Arrays.asList("value", "hour", "day", "peak", "lead");

    @ConfigValue(value = "factiontop-settings.history.payout-at", file = "factions.yml")
    private long payoutAt = 0L;

    @ConfigValue(value = "factiontop-settings.history.gateway", file = "factions.yml")
    private boolean historyGateway = false;

    @ConfigValue(value = "factiontop-settings.enabled", file = "factions.yml")
    private boolean enabled = true;

    @ConfigValue(value = "factiontop-settings.entries", file = "factions.yml")
    private int entries = 10;

    @ConfigValue(value = "factiontop-settings.broadcast-changes.enabled", file = "factions.yml")
    private boolean broadcastChanges = true;

    @ConfigValue(value = "factiontop-settings.broadcast-changes.places", file = "factions.yml")
    private int broadcastPlaces = 3;

    @ConfigValue(value = "factiontop-settings.broadcast-changes.entry", file = "factions.yml")
    private String broadcastEntry = "";

    @ConfigValue(value = "factiontop-settings.message.tooltip", file = "factions.yml")
    private List<String> tooltip = Collections.emptyList();

    @ConfigValue(value = "factiontop-settings.message.header", file = "factions.yml")
    private String header = "";

    @ConfigValue(value = "factiontop-settings.message.empty", file = "factions.yml")
    private String empty = "";

    @ConfigValue(value = "factiontop-settings.message.entry", file = "factions.yml")
    private String entry = "";

    @ConfigValue(value = "factiontop-settings.message.footer", file = "factions.yml")
    private String footer = "";

    @ConfigValue(value = "factiontop-settings.time-elapsed", file = "factions.yml")
    private long timeElapsedMillis = 120_000L;

    @ConfigValue(value = "faction-settings.ftop-value-inside-baseregion-only", file = "factions.yml")
    private boolean valueInsideBaseRegion = true;

    @ConfigValue(value = "factiontop-settings.chunks-per-tick", file = "factions.yml")
    private int chunksPerTick = 30;

    @ConfigValue(value = "factiontop-settings.update-interval", file = "factions.yml")
    private long updateIntervalMillis = 1_800_000L;

    @ConfigValue(
            value = "factiontop-settings.spawner-values",
            file = "factions.yml",
            adapter = FactionTopAdapter.SpawnerValues.class,
            writeDefault = false
    )
    private Map<EntityType, Double> spawnerValues = Collections.emptyMap();

    @ConfigValue(
            value = "factiontop-settings.block-values",
            file = "factions.yml",
            adapter = FactionTopAdapter.BlockValues.class,
            writeDefault = false
    )
    private Map<Material, Double> blockValues = Collections.emptyMap();

    @ConfigValue(
            value = "factiontop-settings.item-values",
            file = "factions.yml",
            adapter = FactionTopAdapter.ItemValues.class,
            writeDefault = false
    )
    private Map<String, ItemValue> itemValues = Collections.emptyMap();

    public void validateHistory() {
        if (historyLimit < 2 || historyLimit > 720 || maxGapSeconds < 1 || maxGapSeconds > 86400
                || payoutAt < 0 || categories.isEmpty() || categories.size() > 5
                || !Arrays.asList("value", "hour", "day", "peak", "lead").containsAll(categories)
                || categories.stream().distinct().count() != categories.size()) {
            throw new IllegalArgumentException("Invalid Faction Top history settings");
        }
    }
}
