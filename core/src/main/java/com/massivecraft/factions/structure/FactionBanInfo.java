package com.massivecraft.factions.structure;

public class FactionBanInfo {

    // FPlayer IDs
    private final String punisher;
    private final String banned;
    private final long time;

    public FactionBanInfo(String punisher, String banned, long time) {
        this.punisher = punisher;
        this.banned = banned;
        this.time = time;
    }

    /**
     * Get the FPlayer ID of the player who issued the ban.
     *
     * @return FPlayer ID.
     */
    public String getPunisher() {
        return this.punisher;
    }

    /**
     * Get the FPlayer ID of the player who got banned.
     *
     * @return FPlayer ID.
     */
    public String getBanned() {
        return banned;
    }

    /**
     * Get the server time when the ban was issued.
     *
     * @return system timestamp.
     */
    public long getTime() {
        return time;
    }
}
