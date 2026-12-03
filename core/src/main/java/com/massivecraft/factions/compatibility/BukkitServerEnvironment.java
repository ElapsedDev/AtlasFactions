package com.massivecraft.factions.compatibility;

import org.bukkit.Bukkit;

public final class BukkitServerEnvironment {

    private BukkitServerEnvironment() {}

    public static ServerEnvironment detect() {
        String craftPackage = Bukkit.getServer().getClass().getPackage().getName();

        return new ServerEnvironment(
                Bukkit.getName(),
                Bukkit.getVersion(),
                Bukkit.getBukkitVersion(),
                craftPackage,
                javaVersion(System.getProperty("java.specification.version"))
        );
    }

    static int javaVersion(String value) {
        if (value == null || value.trim().isEmpty()) return 0;

        String normalized = value.trim();
        if (normalized.startsWith("1.")) normalized = normalized.substring(2);

        int separator = normalized.indexOf('.');
        if (separator >= 0) normalized = normalized.substring(0, separator);

        try {
            return Integer.parseInt(normalized);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }
}
