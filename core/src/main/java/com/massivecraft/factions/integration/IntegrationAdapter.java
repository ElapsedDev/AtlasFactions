package com.massivecraft.factions.integration;


public interface IntegrationAdapter {

    default String getId() {
        return getName();
    }

    String getName();

    default void close() {}
}
