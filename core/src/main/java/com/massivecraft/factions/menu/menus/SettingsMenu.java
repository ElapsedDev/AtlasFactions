package com.massivecraft.factions.menu.menus;

/**
 * Stable owner for player setting identifiers exposed by the public FPlayer API.
 */
public final class SettingsMenu {

    private SettingsMenu() {}

    public enum FactionSettings {
        GUI,
        TRACKER,
        SPAWNER_MONITOR,
        LOGIN_MONITOR,
        CLAIM_CHANGES,
        FLY,
        FRIENDLY_FIRE
    }
}
