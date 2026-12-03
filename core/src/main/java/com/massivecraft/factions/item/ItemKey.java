package com.massivecraft.factions.item;

import java.util.Objects;

/**
 * Stable, type-safe pointer to a configured item section.
 */
public interface ItemKey {

    String getPath();

    static ItemKey of(String path) {
        final String itemPath = Objects.requireNonNull(path, "path");
        return () -> itemPath;
    }
}
