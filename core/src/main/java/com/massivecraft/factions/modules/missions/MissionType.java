package com.massivecraft.factions.modules.missions;

public enum MissionType {

    BLOCK_BREAK("Break Blocks", true),
    BLOCK_PLACE("Place Blocks", true),
    FISH("Fishing", false),
    ENTITY_KILL("Kills", true),
    KOTH_CAPTURE("Koths Capture", false),
    DISTANCE_TRAVEL("Distance Travel", false),
    EXP_GAINED("Exp Gained", false),
    PEARL_USE("Pearl Usage", false),
    BOW_HITS("Bow Hits", false),
    DAMAGE_DEALT("Damage Dealt", false),
    FACTIONS_RAIDED("Factions Raided", false),
    AMOUNT_SOLD("Amount Sold", false);

    private String displayName;
    private boolean typeNeeded;

    MissionType(String displayName, boolean needsType) {
        this.displayName = displayName;
        this.typeNeeded = needsType;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isTypeNeeded() {
        return typeNeeded;
    }

    public static MissionType matchMission(String name) {
        for (MissionType missionType : values()) {
            if (missionType.name().equalsIgnoreCase(name)) return missionType;
        }
        return null;
    }

}
