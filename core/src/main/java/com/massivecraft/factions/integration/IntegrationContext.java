package com.massivecraft.factions.integration;


import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

public final class IntegrationContext {

    private final String namespace;
    private final Logger logger;
    private final Object dependency;
    private final Map<Class<?>, Object> services;

    public IntegrationContext(String namespace, Logger logger, Object dependency) {
        this(namespace, logger, dependency, Collections.emptyMap());
    }

    private IntegrationContext(
            String namespace,
            Logger logger,
            Object dependency,
            Map<Class<?>, Object> services
    ) {
        this.namespace = Objects.requireNonNull(namespace, "namespace");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.dependency = Objects.requireNonNull(dependency, "dependency");
        this.services = Collections.unmodifiableMap(new HashMap<>(services));
    }

    public String getNamespace() {
        return namespace;
    }

    public Logger getLogger() {
        return logger;
    }

    public Object getDependency() {
        return dependency;
    }

    public <T> IntegrationContext withService(Class<T> type, T service) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(service, "service");

        if (!type.isInstance(service)) {
            throw new IllegalArgumentException("Service does not implement " + type.getName());
        }

        Map<Class<?>, Object> extended = new HashMap<>(services);
        extended.put(type, service);
        return new IntegrationContext(namespace, logger, dependency, extended);
    }

    public <T> T requireService(Class<T> type) {
        Objects.requireNonNull(type, "type");

        Object service = services.get(type);
        if (service == null) {
            throw new IntegrationException("Integration context has no " + type.getName() + " service");
        }

        return type.cast(service);
    }
}
