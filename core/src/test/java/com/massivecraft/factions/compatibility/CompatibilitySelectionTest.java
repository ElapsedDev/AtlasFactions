package com.massivecraft.factions.compatibility;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CompatibilitySelectionTest {

    private final ServerEnvironment environment = new ServerEnvironment(
            "Test",
            "Test (MC: 1.20.4)",
            "1.20.4-R0.1",
            "org.bukkit.craftbukkit.v1_20_R3",
            17
    );

    @Test
    void selectsHighestPrioritySupportedProvider() {
        CompatibilityProvider selected = Compatibility.select(
                environment,
                Arrays.asList(provider("fallback", 10), provider("exact", 100))
        );

        assertEquals("exact", selected.getId());
    }

    @Test
    void rejectsUnknownAndAmbiguousSelections() {
        assertThrows(
                IllegalStateException.class,
                () -> Compatibility.select(environment, Collections.<CompatibilityProvider>emptyList())
        );
        assertThrows(
                IllegalStateException.class,
                () -> Compatibility.select(
                        environment,
                        Arrays.asList(provider("one", 100), provider("two", 100))
                )
        );
    }

    private CompatibilityProvider provider(final String id, final int priority) {
        return new CompatibilityProvider() {
            @Override
            public String getId() {
                return id;
            }

            @Override
            public int getPriority() {
                return priority;
            }

            @Override
            public boolean supports(ServerEnvironment environment) {
                return true;
            }

            @Override
            public CompatibilityAdapter create(String namespace, ServerEnvironment environment) {
                return null;
            }
        };
    }
}
