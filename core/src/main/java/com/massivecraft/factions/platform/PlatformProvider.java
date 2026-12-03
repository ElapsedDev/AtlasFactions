package com.massivecraft.factions.platform;

import com.massivecraft.factions.compatibility.ServerEnvironment;
import org.bukkit.plugin.java.JavaPlugin;

public interface PlatformProvider {

    String getId();

    int getPriority();

    boolean supports(ServerEnvironment environment);

    void configure(JavaPlugin plugin, ServerEnvironment environment,
                   PlatformRuntime.Builder builder);
}
