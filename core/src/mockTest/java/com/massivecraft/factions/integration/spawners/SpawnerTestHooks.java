package com.massivecraft.factions.integration.spawners;

import java.lang.reflect.Field;
import java.util.logging.Logger;

public final class SpawnerTestHooks {

    private SpawnerTestHooks() {
    }

    public static void install(SpawnerIntegration provider) throws ReflectiveOperationException {
        Field instance = SpawnerHook.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, new SafeSpawnerIntegration(provider, Logger.getAnonymousLogger()));
    }
}
