package com.massivecraft.factions.compatibility;


import java.util.Locale;
import java.util.Objects;

public final class ServerEnvironment {

    private final String serverName;
    private final String serverVersion;
    private final String bukkitVersion;
    private final String craftPackage;
    private final MinecraftVersion minecraftVersion;
    private final int javaVersion;

    public ServerEnvironment(String serverName, String serverVersion, String bukkitVersion,
                             String craftPackage, int javaVersion) {
        this.serverName = normalize(serverName, "unknown");
        this.serverVersion = normalize(serverVersion, "unknown");
        this.bukkitVersion = normalize(bukkitVersion, "unknown");
        this.craftPackage = normalize(craftPackage, "unknown");
        this.minecraftVersion = firstVersion(bukkitVersion, serverVersion);
        this.javaVersion = javaVersion;
    }

    private MinecraftVersion firstVersion(String primary, String secondary) {
        MinecraftVersion detected = MinecraftVersion.parse(primary);
        return detected != null ? detected : MinecraftVersion.parse(secondary);
    }

    private String normalize(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    public String getServerName() {
        return serverName;
    }

    public String getServerVersion() {
        return serverVersion;
    }

    public String getBukkitVersion() {
        return bukkitVersion;
    }

    public String getCraftPackage() {
        return craftPackage;
    }

    public MinecraftVersion getMinecraftVersion() {
        return minecraftVersion;
    }

    public int getJavaVersion() {
        return javaVersion;
    }

    public boolean hasServerMarker(String marker) {
        if (marker == null || marker.trim().isEmpty()) return false;

        String identity = (serverName + " " + serverVersion + " " + bukkitVersion)
                .toLowerCase(Locale.ROOT);
        return identity.contains(marker.trim().toLowerCase(Locale.ROOT));
    }

    public String getNmsRevision() {
        int separator = craftPackage.lastIndexOf('.');
        String candidate = separator < 0 ? craftPackage : craftPackage.substring(separator + 1);
        return candidate.matches("v[0-9]+_[0-9]+_R[0-9]+") ? candidate : "unversioned";
    }

    @Override
    public String toString() {
        return serverName + " " + Objects.toString(minecraftVersion, "unknown")
                + " / Java " + javaVersion + " / " + getNmsRevision();
    }
}
