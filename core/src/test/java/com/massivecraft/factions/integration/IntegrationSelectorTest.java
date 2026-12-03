package com.massivecraft.factions.integration;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IntegrationSelectorTest {

    private final IntegrationEnvironment environment = new IntegrationEnvironment("WorldGuard", "7.0.4", true);
    private final IntegrationContext context = new IntegrationContext(
            "atlasfactions",
            Logger.getLogger("integration-test"),
            new Object()
    );

    @Test
    void selectsHighestPrioritySupportedProviderForDependency() {
        TestAdapter fallback = new TestAdapter("fallback");
        TestAdapter exact = new TestAdapter("exact");

        IntegrationAdapter selected = IntegrationSelector.select(
                environment,
                context,
                Arrays.asList(
                        provider("other", "Vault", 1000, fallback),
                        provider("fallback", "WorldGuard", 10, fallback),
                        provider("exact", "WorldGuard", 100, exact)
                )
        );

        assertSame(exact, selected);
    }

    @Test
    void rejectsMissingAndAmbiguousProviders() {
        assertThrows(
                IntegrationException.class,
                () -> IntegrationSelector.select(
                        environment,
                        context,
                        Collections.<IntegrationProvider<IntegrationAdapter>>emptyList()
                )
        );
        assertThrows(
                IntegrationException.class,
                () -> IntegrationSelector.select(
                        environment,
                        context,
                        Arrays.asList(
                                provider("one", "WorldGuard", 100, new TestAdapter("one")),
                                provider("two", "WorldGuard", 100, new TestAdapter("two"))
                        )
                )
        );
    }

    @Test
    void wrapsProviderFailuresAndRejectsNullAdapters() {
        IntegrationProvider<IntegrationAdapter> failing = new IntegrationProvider<IntegrationAdapter>() {
            @Override
            public String getId() {
                return "failing";
            }

            @Override
            public String getDependencyName() {
                return "WorldGuard";
            }

            @Override
            public int getPriority() {
                return 100;
            }

            @Override
            public boolean supports(IntegrationEnvironment environment) {
                return true;
            }

            @Override
            public IntegrationAdapter create(IntegrationContext context, IntegrationEnvironment environment) {
                throw new IllegalStateException("synthetic failure");
            }
        };

        assertThrows(
                IntegrationException.class,
                () -> IntegrationSelector.select(environment, context, Collections.singletonList(failing))
        );
        assertThrows(
                IntegrationException.class,
                () -> IntegrationSelector.select(
                        environment,
                        context,
                        Collections.singletonList(provider("null", "WorldGuard", 100, null))
                )
        );
    }

    @Test
    void parsesOnlyLeadingDependencyMajorVersions() {
        assertEquals(7, environment.getMajorVersion());
        assertEquals(0, environment.getMinorVersion());
        assertEquals(6, new IntegrationEnvironment("WorldGuard", "v6.2.2", true).getMajorVersion());
        assertEquals(18, new IntegrationEnvironment("Essentials", "2.18.0.0", true).getMinorVersion());
        assertEquals(-1, new IntegrationEnvironment("WorldGuard", "custom-build-7", true).getMajorVersion());
    }

    @Test
    void integrationContextAddsTypedServicesWithoutMutatingTheOriginal() {
        IntegrationContext extended = context.withService(CharSequence.class, "resolver");

        assertEquals("resolver", extended.requireService(CharSequence.class));
        assertThrows(IntegrationException.class, () -> context.requireService(CharSequence.class));
    }

    private IntegrationProvider<IntegrationAdapter> provider(
            final String id,
            final String dependencyName,
            final int priority,
            final IntegrationAdapter adapter
    ) {
        return new IntegrationProvider<IntegrationAdapter>() {
            @Override
            public String getId() {
                return id;
            }

            @Override
            public String getDependencyName() {
                return dependencyName;
            }

            @Override
            public int getPriority() {
                return priority;
            }

            @Override
            public boolean supports(IntegrationEnvironment environment) {
                return true;
            }

            @Override
            public IntegrationAdapter create(IntegrationContext context, IntegrationEnvironment environment) {
                return adapter;
            }
        };
    }

    private static final class TestAdapter implements IntegrationAdapter {

        private final String id;

        private TestAdapter(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public String getName() {
            return id;
        }

        @Override
        public void close() {}
    }
}
