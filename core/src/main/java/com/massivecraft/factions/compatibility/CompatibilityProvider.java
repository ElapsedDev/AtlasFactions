package com.massivecraft.factions.compatibility;

public interface CompatibilityProvider {

    String getId();

    int getPriority();

    boolean supports(ServerEnvironment environment);

    CompatibilityAdapter create(String namespace, ServerEnvironment environment);
}
