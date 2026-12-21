package com.massivecraft.factions.integration.permissions.luckperms.v5;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.cacheddata.CachedDataManager;
import net.luckperms.api.cacheddata.CachedPermissionData;
import net.luckperms.api.context.ContextManager;
import net.luckperms.api.model.user.User;
import net.luckperms.api.model.user.UserManager;
import net.luckperms.api.query.QueryOptions;
import net.luckperms.api.util.Tristate;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfflinePermissionTest {

    @Test
    void eachActionReloadsTheUserAndRequiresAllServerGrants() {
        UUID id = UUID.randomUUID();
        String[] required = {"factions.link", "factions.api", "factions.open"};
        Map<String, Tristate> permissions = new HashMap<>();
        for (String node : required) permissions.put(node, Tristate.TRUE);
        QueryOptions options = stub(QueryOptions.class, (target, method, args) -> null);
        ContextManager contexts = stub(ContextManager.class, (target, method, args) -> {
            assertEquals("getStaticQueryOptions", method.getName());
            return options;
        });
        CachedPermissionData checks = stub(CachedPermissionData.class, (target, method, args) -> {
            assertEquals("checkPermission", method.getName());
            return permissions.getOrDefault(args[0], Tristate.UNDEFINED);
        });
        CachedDataManager cache = stub(CachedDataManager.class, (target, method, args) -> {
            assertEquals("getPermissionData", method.getName());
            assertSame(options, args[0]);
            return checks;
        });
        User user = stub(User.class, (target, method, args) -> {
            if (method.getName().equals("getUniqueId")) return id;
            assertEquals("getCachedData", method.getName());
            return cache;
        });
        AtomicInteger loads = new AtomicInteger();
        AtomicReference<CompletableFuture<User>> next = new AtomicReference<>(new CompletableFuture<>());
        UserManager users = stub(UserManager.class, (target, method, args) -> {
            assertEquals("loadUser", method.getName());
            assertEquals(id, args[0]);
            loads.incrementAndGet();
            return next.get();
        });
        LuckPerms service = stub(LuckPerms.class, (target, method, args) -> {
            if (method.getName().equals("getContextManager")) return contexts;
            assertEquals("getUserManager", method.getName());
            return users;
        });

        LuckPerms5PermissionIntegration integration = new LuckPerms5PermissionIntegration(service);
        CompletableFuture<Boolean> first = integration.checkOffline(id, required);
        assertFalse(first.isDone());
        next.get().complete(user);
        assertTrue(first.join());
        for (String node : required) {
            permissions.put(node, Tristate.FALSE);
            assertFalse(integration.checkOffline(id, required).join());
            permissions.remove(node);
            assertFalse(integration.checkOffline(id, required).join());
            permissions.put(node, Tristate.TRUE);
        }
        next.set(new CompletableFuture<>());
        next.get().completeExceptionally(new IllegalStateException("Lookup unavailable"));
        assertThrows(CompletionException.class, () -> integration.checkOffline(id, required).join());
        assertEquals(8, loads.get());
    }

    private static <T> T stub(Class<T> api, InvocationHandler handler) {
        return api.cast(Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[]{api}, handler));
    }
}
