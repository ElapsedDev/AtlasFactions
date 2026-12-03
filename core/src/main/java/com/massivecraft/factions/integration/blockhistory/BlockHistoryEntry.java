package com.massivecraft.factions.integration.blockhistory;


public final class BlockHistoryEntry {

    private final long time;
    private final String action;
    private final String player;
    private final String blockType;

    public BlockHistoryEntry(long time, String action, String player, String blockType) {
        this.time = Math.max(0L, time);
        this.action = normalize(action);
        this.player = normalize(player);
        this.blockType = normalize(blockType);
    }

    public long getTime() {
        return time;
    }

    public String getAction() {
        return action;
    }

    public String getPlayer() {
        return player;
    }

    public String getBlockType() {
        return blockType;
    }

    private String normalize(String value) {
        return value == null ? "" : value;
    }
}
