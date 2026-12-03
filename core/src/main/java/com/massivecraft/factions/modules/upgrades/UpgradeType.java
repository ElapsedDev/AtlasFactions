package com.massivecraft.factions.modules.upgrades;

public enum UpgradeType {

    SPAWNER(Type.MULTIPLIER),
    EXP(Type.MULTIPLIER),
    CROPS(Type.MULTIPLIER),
    MMCO(Type.MULTIPLIER),
    OUTPOST_CAPTURE_SPEED(Type.MULTIPLIER),
    TOKEN_BOOSTER(Type.MULTIPLIER),
    CHEST_STORAGE(Type.EXPANSION),
    ALTS(Type.EXPANSION),
    TNT_STORAGE(Type.EXPANSION),
    SAND_ALTS(Type.EXPANSION),
    CHUNK_LOADER(Type.EXPANSION),
    RAID_CLAIMS(Type.EXPANSION),
    SHIELD_TIME(Type.EXPANSION),
    WARPS(Type.EXPANSION),
    WATERPROOF_REDSTONE(Type.UNLOCK),
    DISGUISES(Type.UNLOCK);

    private Type type;

    UpgradeType(Type type) {
        this.type = type;
    }

    public Type getType() {
        return type;
    }

    public enum Type {
        MULTIPLIER,
        EXPANSION,
        UNLOCK
    }

}
