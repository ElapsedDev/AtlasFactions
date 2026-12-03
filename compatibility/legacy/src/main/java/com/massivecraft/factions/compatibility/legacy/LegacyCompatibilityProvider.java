package com.massivecraft.factions.compatibility.legacy;

import com.massivecraft.factions.compatibility.CompatibilityAdapter;
import com.massivecraft.factions.compatibility.CompatibilityProvider;
import com.massivecraft.factions.compatibility.MinecraftVersion;
import com.massivecraft.factions.compatibility.ServerEnvironment;

public final class LegacyCompatibilityProvider implements CompatibilityProvider {

    @Override
    public String getId() {
        return "bukkit-legacy";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public boolean supports(ServerEnvironment environment) {
        MinecraftVersion version = environment.getMinecraftVersion();
        return version != null
                && version.isAtLeast(1, 8, 0)
                && version.isBefore(1, 17, 0)
                && LegacyCompatibilityAdapter.supportsNms(environment.getNmsRevision());
    }

    @Override
    public CompatibilityAdapter create(String namespace, ServerEnvironment environment) {
        return new LegacyCompatibilityAdapter(environment);
    }
}
