package com.massivecraft.factions.integration;


public interface IntegrationProvider<T extends IntegrationAdapter> {

    String getId();

    String getDependencyName();

    int getPriority();

    boolean supports(IntegrationEnvironment environment);

    T create(IntegrationContext context, IntegrationEnvironment environment);
}
