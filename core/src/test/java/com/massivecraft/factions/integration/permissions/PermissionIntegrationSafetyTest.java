package com.massivecraft.factions.integration.permissions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

class PermissionIntegrationSafetyTest {

    @Test
    void unavailableIntegrationNeverGrantsAccess() {
        PermissionIntegration unavailable = new UnavailablePermissionIntegration();

        assertFalse(unavailable.hasPermission(null, "factions.admin"));
        assertFalse(unavailable.hasPermission(null, "factions.admin", true));
    }

    @Test
    void preservesEstablishedPermissionHookMethodDescriptors() throws NoSuchMethodException {
        assertSame(void.class, PermissionHook.class.getDeclaredMethod("integrate").getReturnType());
        assertSame(
                PermissionIntegration.class,
                PermissionHook.class.getDeclaredMethod("getInstance").getReturnType()
        );
    }
}
