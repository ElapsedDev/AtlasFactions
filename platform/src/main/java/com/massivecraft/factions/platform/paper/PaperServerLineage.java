package com.massivecraft.factions.platform.paper;

import com.massivecraft.factions.compatibility.ServerEnvironment;

public final class PaperServerLineage {

    private static final String[] SUPPORTED_MARKERS = {
            "paper",
            "purpur",
            "pufferfish",
            "tuinity",
            "airplane",
            "leaf",
            "leaves",
            "canvas"
    };

    private PaperServerLineage() {}

    public static boolean supports(ServerEnvironment environment) {
        if (environment == null || environment.hasServerMarker("folia")) return false;

        for (String marker : SUPPORTED_MARKERS) {
            if (environment.hasServerMarker(marker)) return true;
        }

        return false;
    }
}
