package com.massivecraft.factions.integration;


import java.util.Objects;

public final class IntegrationStatus {

    private final String integrationId;
    private final IntegrationState state;
    private final String dependencyName;
    private final String dependencyVersion;
    private final String adapterId;
    private final String detail;

    public IntegrationStatus(String integrationId, IntegrationState state, String dependencyName,
                             String dependencyVersion, String adapterId, String detail) {
        this.integrationId = Objects.requireNonNull(integrationId, "integrationId");
        this.state = Objects.requireNonNull(state, "state");
        this.dependencyName = normalize(dependencyName);
        this.dependencyVersion = normalize(dependencyVersion);
        this.adapterId = normalize(adapterId);
        this.detail = normalize(detail);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    public String getIntegrationId() {
        return integrationId;
    }

    public IntegrationState getState() {
        return state;
    }

    public String getDependencyName() {
        return dependencyName;
    }

    public String getDependencyVersion() {
        return dependencyVersion;
    }

    public String getAdapterId() {
        return adapterId;
    }

    public String getDetail() {
        return detail;
    }

    public boolean isActive() {
        return state == IntegrationState.ACTIVE;
    }

    @Override
    public String toString() {
        String dependency = dependencyName.isEmpty()
                ? "no dependency"
                : dependencyName + (dependencyVersion.isEmpty() ? "" : " " + dependencyVersion);
        String adapter = adapterId.isEmpty() ? "" : ", adapter=" + adapterId;
        String description = detail.isEmpty() ? "" : ", detail=" + detail;

        return integrationId + ": " + state + " (" + dependency + adapter + description + ")";
    }
}
