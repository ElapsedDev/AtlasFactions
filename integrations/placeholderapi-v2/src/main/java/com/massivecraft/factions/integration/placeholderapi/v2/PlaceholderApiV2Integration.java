package com.massivecraft.factions.integration.placeholderapi.v2;

import com.massivecraft.factions.integration.IntegrationException;
import com.massivecraft.factions.integration.placeholders.PlaceholderIntegration;
import com.massivecraft.factions.integration.placeholders.PlaceholderResolver;
import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.PlaceholderAPIPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clip.placeholderapi.expansion.Relational;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class PlaceholderApiV2Integration extends PlaceholderExpansion
        implements PlaceholderIntegration, Relational {

    private final PlaceholderResolver resolver;
    private final String dependencyVersion;

    public PlaceholderApiV2Integration(
            Object dependency,
            PlaceholderResolver resolver,
            String dependencyVersion
    ) {
        if (!(dependency instanceof PlaceholderAPIPlugin)) {
            throw new IntegrationException("Detected PlaceholderAPI plugin has an incompatible main class");
        }

        this.resolver = Objects.requireNonNull(resolver, "resolver");
        this.dependencyVersion = Objects.requireNonNull(dependencyVersion, "dependencyVersion");

        if (!register()) {
            throw new IntegrationException(
                    "PlaceholderAPI rejected the " + resolver.getIdentifier() + " expansion registration"
            );
        }
    }

    @Override
    public String getId() {
        return "placeholderapi-v2";
    }

    @NotNull
    @Override
    public String getIdentifier() {
        return resolver.getIdentifier();
    }

    @NotNull
    @Override
    public String getAuthor() {
        return resolver.getAuthor();
    }

    @NotNull
    @Override
    public String getVersion() {
        return resolver.getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Nullable
    @Override
    public String onRequest(@Nullable OfflinePlayer player, @NotNull String placeholder) {
        return resolver.resolve(player, placeholder);
    }

    @Override
    public String onPlaceholderRequest(Player first, Player second, String placeholder) {
        return resolver.resolveRelational(first, second, placeholder);
    }

    @Override
    public String replace(OfflinePlayer player, String text) {
        return PlaceholderAPI.setPlaceholders(player, text);
    }

    @Override
    public String getIntegrationName() {
        return "PlaceholderAPI " + dependencyVersion;
    }

    @Override
    public void close() {
        if (isRegistered() && !unregister()) {
            throw new IntegrationException(
                    "PlaceholderAPI rejected the " + getIdentifier() + " expansion unregistration"
            );
        }
    }
}
