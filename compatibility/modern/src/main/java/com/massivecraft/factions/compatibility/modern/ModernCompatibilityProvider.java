package com.massivecraft.factions.compatibility.modern;

import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.compatibility.CompatibilityProvider;
import com.massivecraft.factions.compatibility.MinecraftVersion;
import com.massivecraft.factions.compatibility.ServerEnvironment;

public final class ModernCompatibilityProvider implements CompatibilityProvider {

    @Override
    public String getId() {
        return "bukkit-modern";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(ServerEnvironment environment) {
        MinecraftVersion version = environment.getMinecraftVersion();
        return version != null
                && version.isAtLeast(1, 17, 0);
    }

    @Override
    public CompatibilityAdapter create(String namespace, ServerEnvironment environment) {
        return new ModernCompatibilityAdapter(namespace, environment);
    }
}
