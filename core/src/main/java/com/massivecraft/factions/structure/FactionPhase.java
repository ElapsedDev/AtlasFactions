package com.massivecraft.factions.structure;

import lombok.Getter;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Getter
public final class FactionPhase {

    private final String name;
    private final Set<FactionRestriction> restrictions;

    public FactionPhase(String name, Set<FactionRestriction> restrictions) {
        this.name = name;
        this.restrictions = Collections.unmodifiableSet(new HashSet<>(restrictions));
    }

    public boolean isAllowed(FactionRestriction restriction) {
        return !restrictions.contains(restriction);
    }
}
