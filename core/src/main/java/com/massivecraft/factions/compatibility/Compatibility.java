package com.massivecraft.factions.compatibility;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class Compatibility {

    private static volatile CompatibilityAdapter adapter;

    private Compatibility() {}

    public static void install(CompatibilityAdapter adapter) {
        Compatibility.adapter = Objects.requireNonNull(adapter, "adapter");
    }

    public static boolean isInstalled() {
        return adapter != null;
    }

    public static CompatibilityAdapter get() {
        CompatibilityAdapter current = adapter;

        if (current == null) {
            throw new IllegalStateException("Server compatibility is unavailable outside an active platform.");
        }

        return current;
    }

    public static void reset() {
        adapter = null;
    }

    public static CompatibilityProvider select(ServerEnvironment environment,
                                               Iterable<CompatibilityProvider> providers) {
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(providers, "providers");

        List<CompatibilityProvider> candidates = new ArrayList<>();

        for (CompatibilityProvider provider : providers) {
            if (provider != null && provider.supports(environment)) {
                candidates.add(provider);
            }
        }

        if (candidates.isEmpty()) {
            throw new IllegalStateException("No safe compatibility adapter supports " + environment);
        }

        candidates.sort(Comparator.comparingInt(CompatibilityProvider::getPriority).reversed());

        if (candidates.size() > 1
                && candidates.get(0).getPriority() == candidates.get(1).getPriority()) {
            throw new IllegalStateException(
                    "Ambiguous compatibility adapters for " + environment + ": "
                            + candidates.get(0).getId() + " and " + candidates.get(1).getId()
            );
        }

        return candidates.get(0);
    }
}
