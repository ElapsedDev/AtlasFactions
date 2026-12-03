package com.massivecraft.factions.integration;


import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IntegrationEnvironment {

    private static final Pattern VERSION = Pattern.compile(
            "^[vV]?([0-9]+)(?:\\.([0-9]+))?(?:\\.|$|[-+_])"
    );

    private final String dependencyName;
    private final String dependencyVersion;
    private final boolean enabled;
    private final int majorVersion;
    private final int minorVersion;

    public IntegrationEnvironment(String dependencyName, String dependencyVersion, boolean enabled) {
        this.dependencyName = normalize(dependencyName, "unknown");
        this.dependencyVersion = normalize(dependencyVersion, "unknown");
        this.enabled = enabled;
        int[] version = parseVersion(this.dependencyVersion);
        this.majorVersion = version[0];
        this.minorVersion = version[1];
    }

    private String normalize(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private int[] parseVersion(String version) {
        Matcher matcher = VERSION.matcher(version);
        if (!matcher.find()) return new int[]{-1, -1};

        try {
            int major = Integer.parseInt(matcher.group(1));
            int minor = matcher.group(2) == null ? -1 : Integer.parseInt(matcher.group(2));
            return new int[]{major, minor};
        } catch (NumberFormatException ignored) {
            return new int[]{-1, -1};
        }
    }

    public String getDependencyName() {
        return dependencyName;
    }

    public String getDependencyVersion() {
        return dependencyVersion;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getMajorVersion() {
        return majorVersion;
    }

    public int getMinorVersion() {
        return minorVersion;
    }

    @Override
    public String toString() {
        return dependencyName + " " + dependencyVersion + " (enabled=" + enabled + ")";
    }

    @Override
    public int hashCode() {
        return Objects.hash(dependencyName, dependencyVersion, enabled);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof IntegrationEnvironment)) return false;

        IntegrationEnvironment other = (IntegrationEnvironment) object;
        return enabled == other.enabled
                && dependencyName.equals(other.dependencyName)
                && dependencyVersion.equals(other.dependencyVersion);
    }
}
