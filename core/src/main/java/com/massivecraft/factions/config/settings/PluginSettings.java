package com.massivecraft.factions.config.settings;

import com.massivecraft.factions.config.annotation.ConfigValue;
import lombok.Getter;

@Getter
public final class PluginSettings {

    @ConfigValue("plugin-name")
    private String pluginName = "AtlasFactions";

    @ConfigValue("storage.backend")
    private String storageBackend = "json";

    @ConfigValue("gateway.enabled")
    private boolean gatewayEnabled;

    @ConfigValue("gateway.portal")
    private boolean gatewayPortal;

    @ConfigValue("gateway.web-chat")
    private boolean gatewayWebChat;

    @ConfigValue("gateway.server-chat")
    private boolean gatewayServerChat;

    @ConfigValue("gateway.url")
    private String gatewayUrl = "http://127.0.0.1:8787";

    @ConfigValue("gateway.interval-ticks")
    private int gatewayTicks = 5;

    @ConfigValue("gateway.timeout-ms")
    private int gatewayTimeout = 3000;

    @ConfigValue("gateway.event-queue")
    private int gatewayQueue = 1000;

    @ConfigValue("gateway.member-stats")
    private boolean gatewayActivity;

    @ConfigValue("gateway.coordinates")
    private boolean gatewayCoordinates;

    @ConfigValue("gateway.top-entries")
    private int gatewayTop = 10;
}
