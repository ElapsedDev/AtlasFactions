package com.massivecraft.factions.integration;


import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class IntegrationSelector {

    private IntegrationSelector() {}

    public static <T extends IntegrationAdapter> T select(
            IntegrationEnvironment environment,
            IntegrationContext context,
            Iterable<? extends IntegrationProvider<T>> providers
    ) {
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(providers, "providers");

        List<Candidate<T>> candidates = new ArrayList<>();

        for (IntegrationProvider<T> provider : providers) {
            if (provider == null) continue;

            try {
                String providerId = requireText(provider.getId(), "provider id");
                String dependencyName = requireText(provider.getDependencyName(), "dependency name");
                if (!dependencyName.equalsIgnoreCase(environment.getDependencyName())) continue;
                if (!provider.supports(environment)) continue;

                candidates.add(new Candidate<>(provider, providerId, provider.getPriority()));
            } catch (RuntimeException | LinkageError failure) {
                throw new IntegrationException(
                        "Integration provider " + provider.getClass().getName()
                                + " failed its metadata or support check for " + environment,
                        failure
                );
            }
        }

        if (candidates.isEmpty()) {
            throw new IntegrationException("No integration adapter supports " + environment);
        }

        candidates.sort((left, right) -> Integer.compare(right.priority, left.priority));

        if (candidates.size() > 1
                && candidates.get(0).priority == candidates.get(1).priority) {
            throw new IntegrationException(
                    "Ambiguous integration adapters for " + environment + ": "
                            + candidates.get(0).providerId + " and " + candidates.get(1).providerId
            );
        }

        Candidate<T> selected = candidates.get(0);
        T adapter;

        try {
            adapter = selected.provider.create(context, environment);
        } catch (IntegrationException exception) {
            throw exception;
        } catch (RuntimeException | LinkageError failure) {
            throw new IntegrationException(
                    "Integration adapter " + selected.providerId + " failed to initialize for " + environment,
                    failure
            );
        }

        if (adapter == null) {
            throw new IntegrationException("Integration provider returned no adapter: " + selected.providerId);
        }

        try {
            requireText(adapter.getId(), "adapter id");
        } catch (RuntimeException | LinkageError failure) {
            throw new IntegrationException(
                    "Integration provider returned an invalid adapter: " + selected.providerId,
                    failure
            );
        }

        return adapter;
    }

    private static String requireText(String value, String description) {
        if (value == null || value.trim().isEmpty()) {
            throw new IntegrationException("Integration " + description + " must not be empty");
        }

        return value.trim();
    }

    private static final class Candidate<T extends IntegrationAdapter> {

        private final IntegrationProvider<T> provider;
        private final String providerId;
        private final int priority;

        private Candidate(IntegrationProvider<T> provider, String providerId, int priority) {
            this.provider = provider;
            this.providerId = providerId;
            this.priority = priority;
        }
    }
}
