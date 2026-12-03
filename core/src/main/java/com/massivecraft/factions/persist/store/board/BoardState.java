package com.massivecraft.factions.persist.store.board;

import com.massivecraft.factions.structure.RaidClaim;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * Portable storage state for normal claims and their optional raid metadata.
 */
@Getter
public final class BoardState {

    private Map<String, Map<String, String>> claims;
    private Map<String, Map<String, RaidClaim>> raidClaims;

    public BoardState() {
        this(null, null);
    }

    public BoardState(Map<String, Map<String, String>> claims,
                      Map<String, Map<String, RaidClaim>> raidClaims) {
        this.claims = claims == null ? new HashMap<>() : claims;
        this.raidClaims = raidClaims == null ? new HashMap<>() : raidClaims;
    }
}
