package com.massivecraft.factions.compatibility;


import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MinecraftVersion implements Comparable<MinecraftVersion> {

    private static final Pattern VERSION_PATTERN =
            Pattern.compile("(?:^|[^0-9.])(1|26)\\.([0-9]+)(?:\\.([0-9]+))?");

    private final int major;
    private final int minor;
    private final int patch;

    public MinecraftVersion(int major, int minor, int patch) {
        if (major < 0 || minor < 0 || patch < 0) {
            throw new IllegalArgumentException("Minecraft version numbers cannot be negative");
        }

        this.major = major;
        this.minor = minor;
        this.patch = patch;
    }

    public static MinecraftVersion parse(String value) {
        if (value == null) return null;

        Matcher matcher = VERSION_PATTERN.matcher(value);
        if (!matcher.find()) return null;

        int patch = matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3));
        return new MinecraftVersion(
                Integer.parseInt(matcher.group(1)),
                Integer.parseInt(matcher.group(2)),
                patch
        );
    }

    public boolean isAtLeast(int major, int minor, int patch) {
        return compareTo(new MinecraftVersion(major, minor, patch)) >= 0;
    }

    public boolean isBefore(int major, int minor, int patch) {
        return compareTo(new MinecraftVersion(major, minor, patch)) < 0;
    }

    public int getMajor() {
        return major;
    }

    public int getMinor() {
        return minor;
    }

    public int getPatch() {
        return patch;
    }

    @Override
    public int compareTo(MinecraftVersion other) {
        int result = Integer.compare(major, other.major);
        if (result != 0) return result;

        result = Integer.compare(minor, other.minor);
        if (result != 0) return result;

        return Integer.compare(patch, other.patch);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof MinecraftVersion)) return false;

        MinecraftVersion other = (MinecraftVersion) object;
        return major == other.major && minor == other.minor && patch == other.patch;
    }

    @Override
    public int hashCode() {
        return Objects.hash(major, minor, patch);
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }
}
