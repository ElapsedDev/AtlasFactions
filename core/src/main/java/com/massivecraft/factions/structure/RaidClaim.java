package com.massivecraft.factions.structure;

import lombok.Getter;

/**
 * Metadata for a temporary raid claim. The normal claim owner remains stored by {@code Board}.
 */
@Getter
public final class RaidClaim {

    private String factionId;
    private long createdAt;
    private long expiresAt;

    private RaidClaim() {
    }

    public RaidClaim(String factionId, long createdAt, long expiresAt) {
        if (factionId == null || factionId.trim().isEmpty()) {
            throw new IllegalArgumentException("factionId cannot be empty");
        }

        if (createdAt < 0L) {
            throw new IllegalArgumentException("createdAt cannot be negative");
        }

        if (expiresAt <= createdAt) {
            throw new IllegalArgumentException("expiresAt must be after createdAt");
        }

        this.factionId = factionId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired(long currentTime) {
        return currentTime >= this.expiresAt;
    }
}
