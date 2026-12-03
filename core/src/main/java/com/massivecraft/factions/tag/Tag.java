package com.massivecraft.factions.tag;

interface Tag {

    /**
     * Gets the configured token represented by this tag.
     *
     * @return tag token
     */
    String getTag();

    /**
     * Checks whether this tag occurs in a line.
     *
     * @param line line to inspect
     * @return true when the line contains this tag
     */
    default boolean foundInString(String line) {
        return line != null && line.contains(getTag());
    }
}
