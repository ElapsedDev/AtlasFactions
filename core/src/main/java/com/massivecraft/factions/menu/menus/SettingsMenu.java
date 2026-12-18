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
        FRIENDLY_FIRE,
        MUTE_ALERTS,
        MUTE_PANIC,
        MUTE_LOCATIONS,
        MUTE_TITLES,
        MUTE_SOUNDS,
        HIDE_NAVIGATION,
        TRACK_COMPASS
    }
}
