package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import lombok.Getter;

@Getter
public final class PluginSettings {

    @ConfigValue("plugin-name")
    private String pluginName = "AtlasFactions";

    @ConfigValue("storage.backend")
    private String storageBackend = "json";
}
